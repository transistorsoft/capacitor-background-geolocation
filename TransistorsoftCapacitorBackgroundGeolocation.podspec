require 'json'

package = JSON.parse(File.read(File.join(__dir__, 'package.json')))

Pod::Spec.new do |s|
  s.name = 'TransistorsoftCapacitorBackgroundGeolocation'
  s.version = package['version']
  s.summary = package['description']
  s.license = package['license']
  s.homepage = package['repository']['url']
  s.author = package['author']
  s.source = { :git => package['repository']['url'], :tag => s.version.to_s }
  s.source_files = 'ios/Sources/BackgroundGeolocationPlugin/**/*.{swift,h,m,c,cc,mm,cpp}'
  s.ios.deployment_target  = '15.0'
  s.dependency 'Capacitor'
  # (WO-194) 4.9.0 is the first TSLocationManager that accepts TSBackgroundFetch 4.2 (4.2.1 or any later 4.x), at iOS 15.
  tslm_version = ENV['TSLOCATIONMANAGER_VERSION'] || '~> 4.10.0'
  s.dependency 'TSLocationManager', tslm_version
  s.libraries = 'sqlite3', 'z', 'stdc++'
  s.resource_bundles = {
    'TSLocationManagerPrivacy' => ['ios/Sources/BackgroundGeolocationPlugin/PrivacyInfo.xcprivacy']
  }
  s.static_framework = true
  s.swift_version = '5.1'
end