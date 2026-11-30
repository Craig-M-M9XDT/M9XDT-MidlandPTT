// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
// See LICENSE for licence terms and warranty disclaimer.
import XCTest
import Foundation
@testable import MidlandPTT
final class MidlandGAIATests: XCTestCase {
    func frame(_ event: UInt8) -> Data { Data([0,10,64,3,11,64,event]) }
    func testSubscribe() { XCTAssertEqual(MidlandGAIA.subscribe, Data([0,10,64,1,11])) }
    func testRegistrationAcknowledgement() {
        XCTAssertEqual(MidlandGAIA.registrationAcknowledgement(Data([0,10,192,1,7])), 7)
        XCTAssertEqual(MidlandGAIA.registrationAcknowledgement(Data([0,10,192,1,0,11])), 0)
        XCTAssertNil(MidlandGAIA.registrationAcknowledgement(Data([0,10,192,1])))
        XCTAssertNil(MidlandGAIA.registrationAcknowledgement(Data([0,9,192,1,0])))
        XCTAssertNil(MidlandGAIA.registrationAcknowledgement(MidlandGAIA.subscribe))
        XCTAssertNil(MidlandGAIA.registrationAcknowledgement(frame(0x72)))
    }
    func testRegistrationGateRequiresTransportAndNotificationAck() {
        var gate = RegistrationGate()
        gate.observe(0, fromNotification: true)
        XCTAssertFalse(gate.canEmitEdges)
        gate.begin()
        gate.observe(0, fromNotification: true)
        XCTAssertFalse(gate.canEmitEdges)
        gate.completeTransport()
        XCTAssertTrue(gate.canEmitEdges)
    }
    func testRegistrationGateMissingOrPolledAck() {
        var gate = RegistrationGate()
        gate.begin()
        gate.completeTransport()
        XCTAssertFalse(gate.canEmitEdges)
        gate.observe(0, fromNotification: false)
        XCTAssertFalse(gate.canEmitEdges)
        gate.observe(0, fromNotification: true)
        XCTAssertTrue(gate.canEmitEdges)
    }
    func testRegistrationRejectionIsStickyUntilNewSession() {
        var gate = RegistrationGate()
        gate.begin()
        gate.completeTransport()
        gate.observe(0, fromNotification: true)
        XCTAssertTrue(gate.canEmitEdges)
        gate.observe(7, fromNotification: false)
        XCTAssertFalse(gate.canEmitEdges)
        gate.observe(0, fromNotification: true)
        XCTAssertEqual(gate.rejection, 7)
        XCTAssertFalse(gate.canEmitEdges)
        gate.begin()
        XCTAssertNil(gate.rejection)
        XCTAssertFalse(gate.canEmitEdges)
        gate.completeTransport()
        gate.observe(0, fromNotification: true)
        XCTAssertTrue(gate.canEmitEdges)
    }
    func testRejectedRegistrationCannotBeRescuedByLateAck() {
        var gate = RegistrationGate()
        gate.begin()
        gate.observe(7, fromNotification: true)
        gate.completeTransport()
        gate.observe(0, fromNotification: true)
        XCTAssertFalse(gate.canEmitEdges)
        XCTAssertEqual(gate.rejection, 7)
    }
    func testNormal() {
        XCTAssertEqual(MidlandGAIA.edge(frame(0x72)), .down)
        XCTAssertEqual(MidlandGAIA.edge(frame(0x73)), .up)
        XCTAssertNil(MidlandGAIA.edge(frame(0x70)))
    }
    func testReverse() {
        XCTAssertEqual(MidlandGAIA.edge(frame(0x70), reversed: true), .down)
        XCTAssertEqual(MidlandGAIA.edge(frame(0x71), reversed: true), .up)
        XCTAssertNil(MidlandGAIA.edge(frame(0x72), reversed: true))
    }
    func testReject() {
        XCTAssertNil(MidlandGAIA.edge(Data([0,9,64,3,11,64,114])))
        XCTAssertNil(MidlandGAIA.edge(Data([0,10,192,3,11,64,114])))
        XCTAssertNil(MidlandGAIA.edge(Data([0,10,64,3,11,114])))
        XCTAssertNil(MidlandGAIA.edge(frame(0xff)))
    }
}
