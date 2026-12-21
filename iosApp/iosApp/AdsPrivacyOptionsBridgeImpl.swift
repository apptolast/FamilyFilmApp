import Foundation
import UIKit
import ComposeApp
import UserMessagingPlatform

/// Lets the shared Profile screen open Google's UMP privacy options form, so users in
/// the EEA, UK and Switzerland can change or withdraw their ads consent at any time.
final class AdsPrivacyOptionsBridgeImpl: NSObject, IosAdsPrivacyOptionsBridge {

    func isPrivacyOptionsRequired() -> Bool {
        ConsentInformation.shared.privacyOptionsRequirementStatus == .required
    }

    func presentPrivacyOptionsForm(completion: @escaping @Sendable (String?) -> Void) {
        Task { @MainActor in
            guard let root = Self.topViewController() else {
                AppDiagnostics.record("Privacy options: no view controller to present from", domain: "UMP")
                completion("no view controller")
                return
            }
            do {
                try await ConsentForm.presentPrivacyOptionsForm(from: root)
                completion(nil)
            } catch {
                AppDiagnostics.record(error, context: "UMP presentPrivacyOptionsForm")
                completion(error.localizedDescription)
            }
        }
    }

    @MainActor
    private static func topViewController() -> UIViewController? {
        var top = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
            .first { $0.isKeyWindow }?
            .rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
