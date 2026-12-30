import XCTest
@testable import Goodnight

final class LetterTests: XCTestCase {

    func testLetterTextIsKeptVerbatim() {
        XCTAssertEqual(Letter.recipient, "to 潘姝雅")
        XCTAssertEqual(
            Letter.body,
            "好久不见，虽然偶有几次遇见，但是我也不知道该怎么和你打招呼，不知道该说些什么，" +
                "上一次给你发消息竟然是两个月前吗，我还以为是刚开学呢，时间无情啊，从不会为任何人停留，" +
                "唉，真就和我之前说的一样，一点交集都没有，我觉得我这个人边界感还是挺强的，" +
                "不喜欢未进别人允许就进入别人的生活打扰别人，算了，新年不说旧事，新年快乐，天天开心，" +
                "你笑起来的样子很好看"
        )
        XCTAssertEqual(Letter.wish, "开新年，开心年，万事顺遂。")
        XCTAssertEqual(Letter.signature, "张红超")
        XCTAssertEqual(Letter.dateText, "2026/12/30")
        XCTAssertEqual(
            Letter.lines,
            [Letter.recipient, Letter.body, Letter.wish, Letter.signature, Letter.dateText]
        )
    }

    func testLetterBodyIsOneUnbrokenParagraph() {
        XCTAssertFalse(Letter.body.contains { $0.isWhitespace })
        XCTAssertFalse(Letter.body.contains("。"))
        XCTAssertEqual(Letter.lines.count, 5)
    }
}
