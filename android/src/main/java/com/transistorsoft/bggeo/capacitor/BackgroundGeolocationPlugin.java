package com.transistorsoft.bggeo.capacitor;

import android.app.Activity;

import android.content.Context;
import android.os.Build;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.gms.common.GoogleApiAvailability;
import com.transistorsoft.locationmanager.adapter.BackgroundGeolocation;

import com.transistorsoft.locationmanager.adapter.callback.TSActivityChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSBackgroundTaskCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSAuthorizationCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSConnectivityChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSEmailLogCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSEnabledChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGeofenceCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGeofenceExistsCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGeofencesChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGetCountCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGetGeofenceCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGetGeofencesCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGetLocationsCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSGetLogCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSHeartbeatCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSHttpResponseCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSInsertLocationCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSLocationCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSLocationFilterCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSLocationProviderChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSNotificationActionCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSPlayServicesConnectErrorCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSPowerSaveChangeCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSRequestPermissionCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSScheduleCallback;
import com.transistorsoft.locationmanager.adapter.callback.TSSyncCallback;

import com.transistorsoft.locationmanager.config.TSConfig;
import com.transistorsoft.locationmanager.config.edit.Editor;
import com.transistorsoft.locationmanager.data.LocationModel;
import com.transistorsoft.locationmanager.data.LocationQuery;
import com.transistorsoft.locationmanager.data.SQLQuery;
import com.transistorsoft.locationmanager.device.DeviceInfo;
import com.transistorsoft.locationmanager.device.DeviceSettingsRequest;
import com.transistorsoft.locationmanager.event.ActivityChangeEvent;
import com.transistorsoft.locationmanager.event.AuthorizationEvent;
import com.transistorsoft.locationmanager.event.ConnectivityChangeEvent;
import com.transistorsoft.locationmanager.event.EventName;
import com.transistorsoft.locationmanager.event.GeofenceEvent;
import com.transistorsoft.locationmanager.event.GeofencesChangeEvent;
import com.transistorsoft.locationmanager.event.HeartbeatEvent;
import com.transistorsoft.locationmanager.event.LocationEvent;
import com.transistorsoft.locationmanager.event.LocationFilterEvent;
import com.transistorsoft.locationmanager.event.LocationProviderChangeEvent;
import com.transistorsoft.locationmanager.event.TerminateEvent;
import com.transistorsoft.locationmanager.geofence.TSGeofence;
import com.transistorsoft.locationmanager.http.HttpResponse;
import com.transistorsoft.locationmanager.http.HttpService;
import com.transistorsoft.locationmanager.http.TSAuthorization;
import com.transistorsoft.locationmanager.http.TransistorAuthorizationToken;
import com.transistorsoft.locationmanager.location.TSCurrentPositionRequest;
import com.transistorsoft.locationmanager.location.TSLocation;
import com.transistorsoft.locationmanager.location.TSLocationManager;
import com.transistorsoft.locationmanager.location.TSWatchPositionRequest;
import com.transistorsoft.locationmanager.logger.TSLog;
import com.transistorsoft.locationmanager.scheduler.ScheduleEvent;
import com.transistorsoft.locationmanager.scheduler.TSScheduleManager;
import com.transistorsoft.locationmanager.util.Sensors;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@CapacitorPlugin(name = "BackgroundGeolocation")
public class BackgroundGeolocationPlugin extends Plugin {

    private boolean mReady;

    private static final String BACKGROUND_GEOLOCATION_HEADLESS_CLASSNAME = "BackgroundGeolocationHeadlessTask";

    private static final AtomicInteger sWatchIdCounter = new AtomicInteger(0);

    @Override
    public void load() {
        super.load();

        TSLog.logger.debug("");

        // (WO-190) load() runs on the main thread, inside BridgeActivity.onCreate, and building the SDK here waited for
        // TSConfig's constructor, even one already running on another thread (BootReceiver's), for as long as it ran:
        // an ANR where that is seconds.  The SDK is built on Capacitor's plugin thread instead, queued ahead of every
        // plugin call, so this setup still comes before JavaScript's first one.  Only the Activity goes back to main.
        final Context context = getContext();
        getBridge().execute(() -> {
            TSConfig config = TSConfig.getInstance(context);
            config.setUseCLLocationAccuracy(true);
            Editor ed = config.edit();
            ed.app().setHeadlessJobService(getHeadlessJobService());
            ed.commit();

            final BackgroundGeolocation bgGeo = BackgroundGeolocation.getInstance(context);
            bgGeo.removeListeners();
            getBridge().executeOnMainThread(() -> {
                Activity activity = getActivity();
                if (activity != null) {
                    bgGeo.setActivity(activity);
                }
            });
        });
    }

    private void handlePlayServicesConnectError(Integer errorCode) {
        Activity activity = getActivity();
        GoogleApiAvailability.getInstance().getErrorDialog(activity, errorCode, 1001).show();
    }

    @PluginMethod()
    public void registerPlugin(PluginCall call) {
        JSObject result = new JSObject();
        call.resolve(result);
    }

    @PluginMethod()
    public void ready(PluginCall call) throws JSONException {
        // No options at all (a JavaScript caller omitting the config): ready with an empty config rather than crash.
        JSObject params = call.getObject("options", new JSObject());

        final TSConfig config = TSConfig.getInstance(getContext());

        boolean reset = true;
        if (params.has("reset")) {
            reset = params.getBoolean("reset");
        }

        if (mReady) {
            if (reset) {
                TSLog.logger.warn(TSLog.warn("#ready already called.  Redirecting to #setConfig"));
                setConfig(call);
            } else {
                TSLog.logger.warn(TSLog.warn("#ready already called.  Ignored"));
                JSObject state = JSObject.fromJSONObject(config.toJson(false));
                call.resolve(state);
            }
            return;
        }
        mReady = true;
        registerEventListeners();
        BackgroundGeolocation adapter = BackgroundGeolocation.getInstance(getContext());

        if (config.isFirstBoot()) {
            config.updateWithJSONObject(setHeadlessJobService(params));
        } else {
            if (reset) {
                // One commit: a separate reset() exposed config listeners to the defaults while the SDK is still
                // configured (a recreated Activity's reloaded app calls ready() again) — permission dialogs, SLC churn.
                config.reset(setHeadlessJobService(params));
            } else if (params.has(TSAuthorization.NAME)) {
                JSONObject options = params.getJSONObject(TSAuthorization.NAME);
                Editor ed = config.edit();
                ed.auth().setAuthorization(jsonObjectToMap(options));
                ed.commit();
            }
        }
        adapter.ready(new TSCallback() {
            @Override public void onSuccess() {
                try {
                    call.resolve(JSObject.fromJSONObject(config.toJson(false)));
                } catch (JSONException e) {
                    call.reject(e.getMessage());
                }
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }



    @PluginMethod()
    public void reset(PluginCall call) {
        // reset() without a config sends no options: reset to the defaults (a null here crashed the app).
        JSObject params = call.getObject("options", new JSObject());
        TSConfig config = TSConfig.getInstance(getContext());
        config.reset(setHeadlessJobService(params));
        try {
            call.resolve(JSObject.fromJSONObject(config.toJson(false)));
        } catch (JSONException e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void setConfig(PluginCall call) throws JSONException {
        TSConfig config = TSConfig.getInstance(getContext());
        JSObject params = call.getObject("options", new JSObject());
        params.put("useCLLocationAccuracy", true);
        config.updateWithJSONObject(params);
        call.resolve(JSObject.fromJSONObject(config.toJson(false)));
    }

    @PluginMethod()
    public void getState(PluginCall call) {
        try {
            TSConfig config = TSConfig.getInstance(getContext());
            call.resolve(JSObject.fromJSONObject(config.toJson(false)));
        } catch (JSONException e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void start(final PluginCall call) {
        final TSConfig config = TSConfig.getInstance(getContext());
        getAdapter().start(new TSCallback() {
            @Override public void onSuccess() {
                try {
                    call.resolve(JSObject.fromJSONObject(config.toJson(false)));
                } catch (JSONException e) {
                    call.reject(e.getMessage());
                }
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void startSchedule(PluginCall call) {
        if (getAdapter().startSchedule()) {
            TSConfig config = TSConfig.getInstance(getContext());
            try {
                call.resolve(JSObject.fromJSONObject(config.toJson(false)));
            } catch (JSONException e) {
                call.reject(e.getMessage());
            }
        } else {
            call.reject("Failed to start schedule.  Did you configure a #schedule?");
        }
    }

    @PluginMethod()
    public void stopSchedule(PluginCall call) {
        getAdapter().stopSchedule();
        TSConfig config = TSConfig.getInstance(getContext());
        try {
            call.resolve(JSObject.fromJSONObject(config.toJson(false)));
        } catch (JSONException e) {
            call.reject(e.getMessage());
        }
    }

    private class StartGeofencesCallback implements TSCallback {
        private PluginCall mCallback;
        public StartGeofencesCallback(PluginCall call) {
            mCallback = call;
        }
        @Override public void onSuccess() {
            try {
                mCallback.resolve(JSObject.fromJSONObject(TSConfig.getInstance(getContext()).toJson(false)));
            } catch (JSONException e) {
                mCallback.reject(e.getMessage());
            }
        }
        @Override public void onFailure(String error) {
            mCallback.reject(error);
        }
    }

    @PluginMethod()
    public void startGeofences(final PluginCall call) {
        getAdapter().startGeofences(new StartGeofencesCallback(call));
    }

    @PluginMethod()
    public void stop(PluginCall call) {
        getAdapter().stop(new StopCallback(call));
    }

    private class StopCallback implements TSCallback {
        private PluginCall mCallback;
        public StopCallback(PluginCall call) {
            mCallback = call;
        }
        @Override public void onSuccess() {
            try {
                mCallback.resolve(JSObject.fromJSONObject(TSConfig.getInstance(getContext()).toJson(false)));
            } catch (JSONException e) {
                mCallback.reject(e.getMessage());
            }
        }
        @Override public void onFailure(String error) {
            mCallback.reject(error);
        }
    }

    @PluginMethod()
    public void changePace(final PluginCall call) {
        boolean isMoving = call.getBoolean("isMoving", false);
        // (WO-033) The State the types declare, resolved once the adapter reports success — the
        // same shape start() uses at :219-228.  This resolved an empty payload until now.
        final TSConfig config = TSConfig.getInstance(getContext());
        getAdapter().changePace(isMoving, new TSCallback() {
            @Override public void onSuccess() {
                try {
                    call.resolve(JSObject.fromJSONObject(config.toJson(false)));
                } catch (JSONException e) {
                    call.reject(e.getMessage());
                }
            }
            @Override public void onFailure(String error) { call.reject(error); }
        });
    }

    @PluginMethod()
    public void getProviderState(PluginCall call) {
        try {
            call.resolve(JSObject.fromJSONObject(getAdapter().getProviderState().toJson()));
        } catch (JSONException e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void requestPermission(final PluginCall call) {
        String permission = call.getString("permission");
        TSRequestPermissionCallback callback = new TSRequestPermissionCallback() {
            @Override public void onSuccess(int status) {
                JSObject result = new JSObject();
                result.put("success", true);
                result.put("status", status);
                call.resolve(result);
            }
            @Override public void onFailure(int status) {
                JSObject result = new JSObject();
                result.put("success", false);
                result.put("status", status);
                call.resolve(result);
            }
        };
        // (WO-007) permission ∈ "location" | "motion" | null (null = everything).
        // Null MUST route to the historical no-argument overload here in the bridge:
        // the string overload's own null-guard exists only in tslocationmanager >=
        // the WO-007 release — against an older AAR, handing it null would NPE inside
        // the adapter and crash every legacy requestPermission() call.
        if (permission == null) {
            getAdapter().requestPermission(callback);
        } else {
            getAdapter().requestPermission(permission, callback);
        }
    }

    @PluginMethod()
    public void requestTemporaryFullAccuracy(final PluginCall call) {
        String purpose = call.getString("purpose");
        getAdapter().requestTemporaryFullAccuracy(purpose, new TSRequestPermissionCallback() {
            @Override public void onSuccess(int accuracyAuthorization) {
                JSObject result = new JSObject();
                result.put("accuracyAuthorization", accuracyAuthorization);
                call.resolve(result);
            }
            @Override public void onFailure(int accuracyAuthorization) {
                JSObject result = new JSObject();
                result.put("accuracyAuthorization", accuracyAuthorization);
                call.resolve(result);
            }
        });
    }

    @PluginMethod()
    public void sync(final PluginCall call) {
        getAdapter().sync(new TSSyncCallback() {
            @Override public void onSuccess(List<LocationModel> records) {
                JSArray data = new JSArray();
                for (LocationModel location : records) {
                    data.put(location.json);
                }
                JSObject params = new JSObject();
                params.put("locations", data);
                call.resolve(params);
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void getCurrentPosition(final PluginCall call) {
        JSObject options = call.getObject("options");
        TSCurrentPositionRequest.Builder builder = new TSCurrentPositionRequest.Builder(getContext());

        builder.setCallback(new TSLocationCallback() {
            @Override public void onLocation(LocationEvent event) {
                try {
                    call.resolve(JSObject.fromJSONObject(event.toJson()));
                } catch (JSONException e) {
                    call.reject(e.getMessage());
                }
            }
            @Override public void onError(Integer error) { call.reject(error.toString()); }
        });

        try {
            if (options.has("samples")) {
                builder.setSamples(options.getInt("samples"));
            }
            if (options.has("extras")) {
                builder.setExtras(options.getJSONObject("extras"));
            }
            if (options.has("persist")) {
                builder.setPersist(options.getBoolean("persist"));
            }
            if (options.has("timeout")) {
                builder.setTimeout(options.getInt("timeout"));
            }
            if (options.has("maximumAge")) {
                builder.setMaximumAge(options.getLong("maximumAge"));
            }
            if (options.has("allowStale")) {
                builder.setAllowStale(options.getBoolean("allowStale"));
            }
            if (options.has("desiredAccuracy")) {
                builder.setDesiredAccuracy(options.getInt("desiredAccuracy"));
            }

            getAdapter().getCurrentPosition(builder.build());
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void watchPosition(final PluginCall call) {
        JSObject options = call.getObject("options");

        TSWatchPositionRequest.Builder builder = new TSWatchPositionRequest.Builder(getContext());

        builder.setCallback(new TSLocationCallback() {
            @Override public void onLocation(LocationEvent event) {
                try {
                    if (!hasListeners(EventName.WATCH_POSITION)) {
                        getAdapter().stopWatchPosition(new TSCallback() {
                            @Override public void onSuccess() { }
                            @Override public void onFailure(String s) { }
                        });
                        return;
                    }
                    notifyListeners(EventName.WATCH_POSITION, JSObject.fromJSONObject(event.toJson()));
                } catch (JSONException e) {
                    /// This will probably never fire, but...
                    e.printStackTrace();
                    JSObject result = new JSObject();
                    JSObject error = new JSObject();
                    error.put("code", -1);
                    result.put("error", error);
                    notifyListeners(EventName.WATCH_POSITION, error);
                }
            }
            @Override public void onError(Integer code) {
                JSObject result = new JSObject();
                JSObject error = new JSObject();
                error.put("code", code);
                result.put("error", error);
                notifyListeners(EventName.WATCH_POSITION, result);
            }
        });

        try {
            if (options.has("interval")) {
                builder.setInterval((long) options.getInt("interval"));
            }
            if (options.has("extras")) {
                builder.setExtras(options.getJSONObject("extras"));
            }
            if (options.has("persist")) {
                builder.setPersist(options.getBoolean("persist"));
            }
            if (options.has("desiredAccuracy")) {
                builder.setDesiredAccuracy(options.getInt("desiredAccuracy"));
            }
            int watchId = sWatchIdCounter.incrementAndGet();
            getAdapter().watchPosition(builder.build());
            JSObject result = new JSObject();
            result.put("watchId", watchId);
            call.resolve(result);
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void stopWatchPosition(final PluginCall call) {
        // watchId is accepted for API parity with iOS but Android stops all watches globally.
        getAdapter().stopWatchPosition(new TSCallback() {
            @Override public void onSuccess() { call.resolve(); }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    /// Geofencing
    @PluginMethod()
    public void addGeofence(final PluginCall call) {
        JSObject config = call.getObject("options");
        if (config == null) { call.reject("addGeofence: a geofence object is required"); return; }
        try {
            getAdapter().addGeofence(buildGeofence(config), new TSCallback() {
                @Override public void onSuccess() { call.resolve(); }
                @Override public void onFailure(String error) { call.reject(error); }
            });
        } catch(JSONException | TSGeofence.Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void addGeofences(final PluginCall call) {
        final JSArray data = call.getArray("options");
        if (data == null) { call.reject("addGeofences: an array of geofence objects is required"); return; }
        // (WO-107) Capacitor runs every plugin method on one shared thread, and building a polygon geofence computes
        // its minimum enclosing circle: thousands kept that thread busy, and every plugin call queued behind it.
        // Build on the SDK's pool.
        BackgroundGeolocation.getThreadPool().execute(new Runnable() {
            @Override public void run() {
                List<TSGeofence> geofences = new ArrayList<>();
                for (int i = 0; i < data.length(); i++) {
                    try {
                        geofences.add(buildGeofence(data.getJSONObject(i)));
                    } catch (JSONException | TSGeofence.Exception e) {
                        call.reject(e.getMessage());
                        return;
                    }
                }
                getAdapter().addGeofences(geofences, new TSCallback() {
                    @Override public void onSuccess() {
                        call.resolve();
                    }
                    @Override public void onFailure(String error) {
                        call.reject(error);
                    }
                });
            }
        });
    }

    private TSGeofence buildGeofence(JSONObject config) throws JSONException, TSGeofence.Exception {
        TSGeofence.Builder builder = new TSGeofence.Builder();
        if (config.has("identifier"))       { builder.setIdentifier(config.getString("identifier")); }
        if (config.has("latitude"))         { builder.setLatitude(config.getDouble("latitude")); }
        if (config.has("longitude"))        { builder.setLongitude(config.getDouble("longitude")); }
        if (config.has("radius"))           { builder.setRadius((float) config.getDouble("radius")); }
        if (config.has("notifyOnEntry"))    { builder.setNotifyOnEntry(config.getBoolean("notifyOnEntry")); }
        if (config.has("notifyOnExit"))     { builder.setNotifyOnExit(config.getBoolean("notifyOnExit")); }
        if (config.has("notifyOnDwell"))    { builder.setNotifyOnDwell(config.getBoolean("notifyOnDwell")); }
        if (config.has("loiteringDelay"))   { builder.setLoiteringDelay(config.getInt("loiteringDelay")); }
        if (config.has("extras"))           { builder.setExtras(config.getJSONObject("extras")); }

        if (config.has("vertices")) {
            JSONArray json = config.getJSONArray("vertices");
            List<List<Double>> vertices = new ArrayList<>();
            for (int i=0; i < json.length(); i++) {
                JSONArray jVertex = json.getJSONArray(i);
                vertices.add(Arrays.asList(jVertex.getDouble(0), jVertex.getDouble(1)));
            }
            builder.setVertices(vertices);
        }


        return builder.build();
    }

    @PluginMethod()
    public void getGeofences(final PluginCall call) {
        getAdapter().getGeofences(new TSGetGeofencesCallback() {
            @Override public void onSuccess(List<TSGeofence> geofences) {
                JSArray data = new JSArray();
                for (TSGeofence geofence : geofences) {
                    data.put(geofence.toJson());
                }
                JSObject result = new JSObject();
                result.put("geofences", data);
                call.resolve(result);
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void getGeofence(final PluginCall call) {
        String identifier = call.getString("identifier");
        if (identifier == null) { call.reject("Missing required parameter: identifier"); return; }
        getAdapter().getGeofence(identifier, new TSGetGeofenceCallback() {
            @Override public void onSuccess(TSGeofence geofence) {
                try {
                    call.resolve(JSObject.fromJSONObject(geofence.toJson()));
                } catch(JSONException e) {
                    e.printStackTrace();
                    call.reject(e.getMessage());
                }
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void geofenceExists(final PluginCall call) {
        String identifier = call.getString("identifier");
        if (identifier == null) { call.reject("Missing required parameter: identifier"); return; }
        getAdapter().geofenceExists(identifier, new TSGeofenceExistsCallback() {
            @Override public void onResult(boolean exists) {
                JSObject result = new JSObject();
                result.put("exists", exists);
                call.resolve(result);
            }
        });
    }

    @PluginMethod()
    public void removeGeofence(final PluginCall call) {
        String identifier = call.getString("identifier");
        if (identifier == null) { call.reject("Missing required parameter: identifier"); return; }
        getAdapter().removeGeofence(identifier, new TSCallback() {
            @Override public void onSuccess() {
                call.resolve();
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void removeGeofences(final PluginCall call) {
        final JSArray identifiers = call.getArray("identifiers");
        List<String> rs = new ArrayList<String>();
        try {
            if (identifiers != null) {
                for (int i = 0; i < identifiers.length(); i++) {
                    rs.add(identifiers.getString(i));
                }
            }
            getAdapter().removeGeofences(rs, new TSCallback() {
                @Override public void onSuccess() {
                    call.resolve();
                }
                @Override public void onFailure(String error) {
                    call.reject(error);
                }
            });
        } catch (JSONException e) {
            call.reject(e.getMessage());
            e.printStackTrace();
        }
    }

    @PluginMethod()
    public void getOdometer(PluginCall call) {
        JSObject result = new JSObject();
        result.put("odometer", getAdapter().getOdometer());
        call.resolve(result);
    }

    @PluginMethod()
    public void setOdometer(final PluginCall call) {
        Double value = call.getDouble("odometer");
        getAdapter().setOdometer(value, new TSLocationCallback() {
            @Override public void onLocation(LocationEvent event) {
                try {
                    call.resolve(JSObject.fromJSONObject(event.toJson()));
                } catch (JSONException e) {
                    e.printStackTrace();
                    call.reject(e.getMessage());
                }
            }
            @Override public void onError(Integer error) {
                call.reject(error.toString());
            }
        });
    }

    /// Locations Database

    @PluginMethod()
    public void getLocations(final PluginCall call) {
        LocationQuery query = LocationQuery.fromJson(call.getObject("options"));
        getAdapter().getLocations(query, new TSGetLocationsCallback() {
            @Override public void onSuccess(List<LocationModel> locations) {
                JSArray data = new JSArray();
                for (LocationModel location : locations) {
                    data.put(location.json);
                }
                JSObject params = new JSObject();
                params.put("locations", data);
                call.resolve(params);
            }
            @Override public void onFailure(Integer error) {
                call.reject(error.toString());
            }
        });
    }

    @PluginMethod()
    public void getCount(final PluginCall call) {
        getAdapter().getCount(new TSGetCountCallback() {
            @Override public void onSuccess(Integer count) {
                JSObject params = new JSObject();
                params.put("count", count);
                call.resolve(params);
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void insertLocation(final PluginCall call) {
        JSObject params = call.getObject("options");
        if (params == null) { call.reject("insertLocation: options object with coords is required"); return; }

        getAdapter().insertLocation(params, new TSInsertLocationCallback() {
            @Override public void onSuccess(String uuid) {
                JSObject result = new JSObject();
                result.put("uuid", uuid);
                call.resolve(result);
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void destroyLocations(final PluginCall call) {
        getAdapter().destroyLocations(new TSCallback() {
            @Override public void onSuccess() {
                call.resolve();
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void destroyLocation(final PluginCall call) {
        String uuid = call.getString("uuid");
        if (uuid == null) { call.reject("Missing required parameter: uuid"); return; }
        getAdapter().destroyLocation(uuid, new TSCallback() {
            @Override public void onSuccess() {
                call.resolve();
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    /// Background tasks.
    @PluginMethod()
    public void startBackgroundTask(final PluginCall call) {
        getAdapter().startBackgroundTask(new TSBackgroundTaskCallback() {
            @Override public void onStart(int taskId) {
                JSObject result = new JSObject();
                result.put("taskId", taskId);
                call.resolve(result);
            }
            @Override public void onCancel(int taskId) { } // NO IMPLEMENTATION
        });
    }

    @PluginMethod()
    public void stopBackgroundTask(PluginCall call) {
        Integer taskId = call.getInt("taskId");
        if (taskId == null) { call.reject("Missing required parameter: taskId"); return; }
        getAdapter().stopBackgroundTask(taskId);
        call.resolve();
    }

    /// Logging

    @PluginMethod()
    public void getLog(final PluginCall call) {
        JSONObject params = call.getObject("options");
        try {
            TSLog.getLog(parseSQLQuery(params), new TSGetLogCallback() {
                @Override
                public void onSuccess(String log) {
                    JSObject result = new JSObject();
                    result.put("log", log);
                    call.resolve(result);
                }

                @Override
                public void onFailure(String error) {
                    call.reject(error);
                }
            });
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void destroyLog(final PluginCall call) {
        TSLog.destroyLog(new TSCallback() {
            @Override public void onSuccess() {
                call.resolve();
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void emailLog(final PluginCall call) {
        String email = call.getString("email");
        if (email == null) { call.reject("Missing required parameter: email"); return; }
        JSONObject query = call.getObject("query");

        try {
            TSLog.emailLog(getActivity(), email, parseSQLQuery(query), new TSEmailLogCallback() {
                @Override
                public void onSuccess() {
                    call.resolve();
                }

                @Override
                public void onFailure(String error) {
                    call.reject(error);
                }
            });
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void uploadLog(final PluginCall call) {
        String url = call.getString("url");
        if (url == null) { call.reject("Missing required parameter: url"); return; }
        JSONObject query = call.getObject("query");
        try {
            TSLog.uploadLog(getContext().getApplicationContext(), url, parseSQLQuery(query), new TSCallback() {
                @Override
                public void onSuccess() {
                    call.resolve();
                }

                @Override
                public void onFailure(String error) {
                    call.reject(error);
                }
            });
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    private SQLQuery parseSQLQuery(JSONObject params) throws JSONException {
        SQLQuery query = SQLQuery.create();
        if (params.has(SQLQuery.FIELD_START)) {
            query.setStart(params.getLong(SQLQuery.FIELD_START));
        }
        if (params.has(SQLQuery.FIELD_END)) {
            query.setEnd(params.getLong(SQLQuery.FIELD_END));
        }
        if (params.has(SQLQuery.FIELD_ORDER)) {
            query.setOrder(params.getInt(SQLQuery.FIELD_ORDER));
        }
        if (params.has(SQLQuery.FIELD_LIMIT )) {
            query.setLimit(params.getInt(SQLQuery.FIELD_LIMIT));
        }
        return query;
    }

    @PluginMethod()
    public void log(PluginCall call) {
        String level = call.getString("level");
        String message = call.getString("message");
        TSLog.log(level, message);
        call.resolve();
    }

    /// Device Settings

    @PluginMethod()
    public void getSensors(PluginCall call) {
        JSObject result = new JSObject();
        Sensors sensors = Sensors.getInstance(getContext());

        result.put("platform", "android");
        result.put("accelerometer", sensors.hasAccelerometer());
        result.put("magnetometer", sensors.hasMagnetometer());
        result.put("gyroscope", sensors.hasGyroscope());
        result.put("significant_motion", sensors.hasSignificantMotion());
        call.resolve(result);
    }

    @PluginMethod()
    public void getDeviceInfo(PluginCall call) {
        JSONObject result = DeviceInfo.getInstance(getContext()).toJson();
        try {
            call.resolve(JSObject.fromJSONObject(result));
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod()
    public void isPowerSaveMode(PluginCall call) {
        JSObject result = new JSObject();
        result.put("isPowerSaveMode", getAdapter().isPowerSaveMode());
        call.resolve(result);
    }

    @PluginMethod()
    public void isIgnoringBatteryOptimizations(PluginCall call) {
        JSObject result = new JSObject();
        result.put("isIgnoringBatteryOptimizations", getAdapter().isIgnoringBatteryOptimizations());
        call.resolve(result);
    }

    @PluginMethod()
    public void requestSettings(PluginCall call) {
        String action = call.getString("action");
        DeviceSettingsRequest request = getAdapter().requestSettings(action);
        if (request != null) {
            try {
                call.resolve(JSObject.fromJSONObject(request.toJson()));
            } catch (JSONException e) {
                e.printStackTrace();
                call.reject(e.getMessage());
            }
        } else {
            call.reject("Failed to find " + action + " screen for device " + Build.MANUFACTURER + " " + Build.MODEL + "@" + Build.VERSION.RELEASE);
        }
    }

    @PluginMethod()
    public void showSettings(PluginCall call) {
        String action = call.getString("action");
        boolean didShow = getAdapter().showSettings(action);
        if (didShow) {
            call.resolve();
        } else {
            call.reject("Failed to find " + action + " screen for device " + Build.MANUFACTURER + " " + Build.MODEL + "@" + Build.VERSION.RELEASE);
        }
    }

    @PluginMethod()
    public void playSound(PluginCall call) {
        String soundId = call.getString("soundId");
        getAdapter().startTone(soundId);
        call.resolve();
    }

    /// TransistorAuthorizationToken
    ///
    @PluginMethod()
    public void getTransistorToken(final PluginCall call) {
        String orgname = call.getString("org");
        String username = call.getString("username");
        String url = call.getString("url");

        Context context = getContext();
        TransistorAuthorizationToken.findOrCreate(context, orgname, username, url, new TransistorAuthorizationToken.Callback() {
            @Override public void onSuccess(TransistorAuthorizationToken token) {
                JSObject result = new JSObject();
                result.put("success", true);
                result.put("token", token.toJson());
                call.resolve(result);
            }
            @Override public void onFailure(String error) {
                JSObject result = new JSObject();
                result.put("success", false);
                result.put("status", error);
                result.put("message", error);
                call.resolve(result);
            }
        });
    }

    @PluginMethod()
    public void destroyTransistorToken(PluginCall call) {
        String url = call.getString("url");
        if (url == null) { call.reject("Missing required parameter: url"); return; }
        Context context = getContext();
        TransistorAuthorizationToken.destroyTokenForUrl(context, url, new TSCallback() {
            @Override public void onSuccess() {
                call.resolve();
            }
            @Override public void onFailure(String error) {
                call.reject(error);
            }
        });
    }

    @PluginMethod()
    public void removeAllEventListeners(PluginCall call) {
        removeAllListeners(call);
        TSLog.logger.debug("");
        call.resolve();
    }
    private BackgroundGeolocation getAdapter() {
        return BackgroundGeolocation.getInstance(getContext());
    }

    private JSONObject setHeadlessJobService(JSObject params) {
        params.put("headlessJobService", getHeadlessJobService());
        params.put("useCLLocationAccuracy", true);
        return params;
    }

    private String getHeadlessJobService() {
        return getContext().getPackageName() + "." + BACKGROUND_GEOLOCATION_HEADLESS_CLASSNAME;
    }

    protected void handleOnPause() {

    }
    // (WO-190) handleOnResume and handleOnStop run on the main thread, and at launch load()'s build may still be running
    // on the plugin thread: both ask for TSConfig (TSScheduleManager.getInstance does, first).  They wait for the SDK
    // without blocking main, in order with each other; built, they run at once, as before.
    protected void handleOnStop() {
        final Context context = getContext().getApplicationContext();
        BackgroundGeolocation.getInstanceAsync(context, bgGeo -> {
            TSConfig config = TSConfig.getInstance(context);
            if (config.getEnabled()) {
                TSScheduleManager.getInstance(context).oneShot(TerminateEvent.ACTION, 10000);
            }
        });
    }

    protected void handleOnResume() {
        final Context context = getContext().getApplicationContext();
        BackgroundGeolocation.getInstanceAsync(context,
                bgGeo -> TSScheduleManager.getInstance(context).cancelOneShot(TerminateEvent.ACTION));
    }

    protected void handleOnDestroy() {
        Activity activity = getActivity();
        if (activity != null && activity.isChangingConfigurations()) {
            // Recreated for a configuration change (e.g. Bold text or font size, which the default Capacitor
            // android:configChanges omit): the app is NOT terminating.  Running onActivityDestroy() here stopped
            // tracking (stopOnTerminate) while the app stayed on screen.  The new Bridge reloads the WebView and
            // creates a new plugin instance, whose load() hands the replacement Activity to the SDK (the native
            // LifecycleManager also adopts it on start, as a fallback).  Only this dying WebView's watchPosition must
            // go: its callback is this instance, and nothing else would stop it.  Stop it synchronously, as
            // onActivityDestroy() does, so it cannot land after the reloaded app starts a new watch.
            TSLocationManager.getInstance(getContext()).stopWatchPosition();
            return;
        }
        BackgroundGeolocation.getInstance(getContext()).onActivityDestroy();
    }

    private void registerEventListeners() {
        BackgroundGeolocation bgGeo = getAdapter();
        // Events
        bgGeo.onPlayServicesConnectError((new TSPlayServicesConnectErrorCallback() {
            @Override
            public void onPlayServicesConnectError(int errorCode) {
                handlePlayServicesConnectError(errorCode);
            }
        }));

        bgGeo.onLocation(new TSLocationCallback() {
            @Override
            public void onLocation(LocationEvent event) {
                try {
                    handleEvent(EventName.LOCATION, event.toJson());
                } catch (JSONException e) {
                    TSLog.logger.error(e.getMessage(), e);
                }
            }

            @Override
            public void onError(Integer code) {
                if (!hasListeners(EventName.LOCATION)) return;
                JSObject result = new JSObject();
                result.put("error", code);
                notifyListeners(EventName.LOCATION, result);
            }
        });

        bgGeo.onMotionChange(new TSLocationCallback() {
            @Override public void onLocation(LocationEvent event) {
                if (!hasListeners(EventName.MOTIONCHANGE)) return;

                try {                                        
                    JSObject params = new JSObject();
                    params.put("isMoving", event.isMoving());
                    params.put("location", event.toJson());

                    notifyListeners(EventName.MOTIONCHANGE, params);
                } catch (JSONException e) {
                    TSLog.logger.error(e.getMessage(), e);
                }
            }
            @Override public void onError(Integer integer) {
                if (!hasListeners(EventName.MOTIONCHANGE)) return;
                TSLog.logger.debug("onMotionChange error: " + integer);
            }
        });

        bgGeo.onActivityChange(event -> handleEvent(EventName.ACTIVITYCHANGE, event.toJson()));

        bgGeo.onLocationFilter(event -> handleEvent(EventName.LOCATIONFILTER, event.toJson()));

        bgGeo.onConnectivityChange(new TSConnectivityChangeCallback() {
            @Override
            public void onConnectivityChange(ConnectivityChangeEvent event) {
                if (!hasListeners(EventName.CONNECTIVITYCHANGE)) return;
                JSObject params = new JSObject();
                params.put("connected", event.hasConnection());
                notifyListeners(EventName.CONNECTIVITYCHANGE, params);
            }
        });

        bgGeo.onEnabledChange(new TSEnabledChangeCallback() {
            @Override
            public void onEnabledChange(boolean enabled) {
                if (!hasListeners(EventName.ENABLEDCHANGE)) return;
                JSObject params = new JSObject();
                params.put("value", enabled);
                notifyListeners(EventName.ENABLEDCHANGE, params);
            }
        });

        bgGeo.onGeofence(new TSGeofenceCallback() {
            @Override
            public void onGeofence(GeofenceEvent event) {
                handleEvent(EventName.GEOFENCE, event.toJson());
            }
        });

        bgGeo.onGeofencesChange(new TSGeofencesChangeCallback() {
            @Override
            public void onGeofencesChange(GeofencesChangeEvent event) {
                handleEvent(EventName.GEOFENCESCHANGE, event.toJson());
            }
        });

        bgGeo.onHeartbeat(new TSHeartbeatCallback() {
            @Override
            public void onHeartbeat(HeartbeatEvent event) {
                handleEvent(EventName.HEARTBEAT, event.toJson());
            }
        });

        bgGeo.onHttp(new TSHttpResponseCallback() {
            @Override
            public void onHttpResponse(HttpResponse event) {
                handleEvent(EventName.HTTP, event.toJson());
            }
        });

        bgGeo.onLocationProviderChange(new TSLocationProviderChangeCallback() {
            @Override
            public void onLocationProviderChange(LocationProviderChangeEvent event) {
                handleEvent(EventName.PROVIDERCHANGE, event.toJson());
            }
        });

        bgGeo.onNotificationAction(new TSNotificationActionCallback() {
            @Override
            public void onClick(String button) {
                if (!hasListeners(EventName.NOTIFICATIONACTION)) return;
                JSObject params = new JSObject();
                params.put("value", button);
                notifyListeners(EventName.NOTIFICATIONACTION, params);
            }
        });

        bgGeo.onPowerSaveChange(new TSPowerSaveChangeCallback() {
            @Override
            public void onPowerSaveChange(Boolean enabled) {
                if (!hasListeners(EventName.POWERSAVECHANGE)) return;
                JSObject params = new JSObject();
                params.put("value", enabled);
                notifyListeners(EventName.POWERSAVECHANGE, params);
            }
        });

        bgGeo.onSchedule(new TSScheduleCallback() {
            @Override
            public void onSchedule(ScheduleEvent event) {
                handleEvent(EventName.SCHEDULE, event.getState());
            }
        });

        HttpService.getInstance(getContext()).onAuthorization(new TSAuthorizationCallback() {
            @Override
            public void onResponse(AuthorizationEvent event) {
                handleEvent(EventName.AUTHORIZATION, event.toJson());
            }
        });
    }

    private Map<String, Object> jsonObjectToMap(JSONObject json) throws JSONException {
        Map<String, Object> map = new HashMap<>();
        Iterator<String> keys = json.keys();

        while (keys.hasNext()) {
            String key = keys.next();
            Object value = json.get(key);

            if (value instanceof JSONObject) {
                value = jsonObjectToMap((JSONObject) value);
            } else if (value instanceof JSONArray) {
                value = jsonArrayToList((JSONArray) value);
            } else if (value == JSONObject.NULL) {
                value = null;
            }

            map.put(key, value);
        }
        return map;
    }

    private List<Object> jsonArrayToList(JSONArray array) throws JSONException {
        List<Object> list = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            Object value = array.get(i);

            if (value instanceof JSONObject) {
                value = jsonObjectToMap((JSONObject) value);
            } else if (value instanceof JSONArray) {
                value = jsonArrayToList((JSONArray) value);
            } else if (value == JSONObject.NULL) {
                value = null;
            }

            list.add(value);
        }
        return list;
    }

    private void handleEvent(String name, JSONObject event) {
        if (!hasListeners(name)) return;
        try {
            JSObject params = JSObject.fromJSONObject(event);
            notifyListeners(name, params);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }
}
