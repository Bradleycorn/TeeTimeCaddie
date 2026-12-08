//
//  AppDelegate.swift
//  TeeTimeCaddie
//
//  Created by Brad Ball on 9/9/23.
//

import Foundation
import SwiftUI
import FirebaseCore
import FirebaseAuth
import FirebaseAnalytics
import FirebaseCrashlytics
import FirebasePerformance
import NSExceptionKtCrashlytics
import TeeTimeCaddieKit

// Firebase requires us to use an App Delegate, and to disable method swizzing.
// More Info: https://firebase.google.com/docs/ios/learn-more#swiftui
class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication,
                   didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey : Any]? = nil) -> Bool {

        // Xcode previews launch the app to host the canvas. Starting the Kotlin runtime in that
        // process stops previews from launching in time, and no preview needs Firebase or the SDK:
        // previews render `*Content` views from `preview*` data.
        guard !IS_PREVIEW else { return true }

        FirebaseApp.configure() // do this first
        NSExceptionKt.addReporter(.crashlytics(causedByStrategy: .append))
        TeeTimeCaddieSdk.companion.initialize(useLocalResources: IS_DEBUG_BUILD)
        
        // These values persist across app launches, so you can't just comment out
        // one of these lines to enable/disable. You have to keep the call and change the value.
        Analytics.setAnalyticsCollectionEnabled(!IS_DEBUG_BUILD)
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(!IS_DEBUG_BUILD)
        Performance.sharedInstance().isDataCollectionEnabled = !IS_DEBUG_BUILD
        Performance.sharedInstance().isInstrumentationEnabled = !IS_DEBUG_BUILD

        return true
    }
    
    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        //This is required to setup Firebase Authentication without swizzling.
        //More Info: https://firebase.google.com/docs/auth/ios/phone-auth#appendix:-using-phone-sign-in-without-swizzling
        //      and: https://firebase.google.com/docs/ios/learn-more#swiftui
        Auth.auth().setAPNSToken(deviceToken, type: .prod)

        // Further handling of the device token if needed by the app
        // ...
    }
    
    func application(_ application: UIApplication,
        didReceiveRemoteNotification notification: [AnyHashable : Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void) {

        // Handle Firebase notifications
        if Auth.auth().canHandleNotification(notification) {
            completionHandler(.noData)
            return
        }
        
        // Add other handling here
    }
    
    func application(_ application: UIApplication, open url: URL,
                              options: [UIApplication.OpenURLOptionsKey : Any]) -> Bool {

        // Handle firebase URL's
        if Auth.auth().canHandle(url) {
            return true
        }
        
        // URL not auth related;.
        return false
    }
    
    func scene(_ scene: UIScene, openURLContexts URLContexts: Set<UIOpenURLContext>) {
      for urlContext in URLContexts {
          let url = urlContext.url
          Auth.auth().canHandle(url)
      }
      // URL not auth related; it should be handled separately.
    }
    
}
