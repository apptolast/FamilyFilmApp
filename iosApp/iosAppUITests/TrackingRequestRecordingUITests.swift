import XCTest

/// Drives a fresh launch through the ATT and notification requests so the flow can be screen-recorded for
/// App Review (`xcrun simctl io <device> recordVideo`). Uninstall the app first, or iOS will not ask again.
final class TrackingRequestRecordingUITests: XCTestCase {

    private let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    func testTrackingRequestOnFreshInstall() {
        XCUIApplication().launch()

        let trackingAlert = alert(containing: "track")
        XCTAssertTrue(trackingAlert.waitForExistence(timeout: 20), "ATT request was not presented")
        sleep(3)
        trackingAlert.buttons["Allow"].firstMatch.tap()

        let notificationAlert = alert(containing: "notification")
        if notificationAlert.waitForExistence(timeout: 10) {
            sleep(3)
            notificationAlert.buttons["Allow"].firstMatch.tap()
        }
        sleep(8)
    }

    private func alert(containing text: String) -> XCUIElement {
        springboard.alerts.matching(NSPredicate(format: "label CONTAINS[c] %@", text)).firstMatch
    }
}
