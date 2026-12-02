// Optional macOS check: validate the regex and substitution with WebKit's
// public content-rule compiler. Node tests separately validate the DNR schema.
import Foundation
import WebKit

let path = CommandLine.arguments.dropFirst().first ?? "safari/extension/rules.json"
let data = try Data(contentsOf: URL(fileURLWithPath: path))
let rules = try JSONSerialization.jsonObject(with: data) as! [[String: Any]]
let condition = rules[0]["condition"] as! [String: Any]
let action = rules[0]["action"] as! [String: Any]
let redirect = action["redirect"] as! [String: String]
let compiledRule: [String: Any] = [
    "trigger": [
        "url-filter": condition["regexFilter"]!,
        "url-filter-is-case-sensitive": condition["isUrlFilterCaseSensitive"]!
    ],
    "action": [
        "type": "redirect",
        "redirect": ["regex-substitution": redirect["regexSubstitution"]!]
    ]
]
let encoded = try JSONSerialization.data(withJSONObject: [compiledRule])
let store = WKContentRuleListStore.default()!
let name = "polar-rule-test-" + UUID().uuidString
var done = false
var passed = false
store.compileContentRuleList(
    forIdentifier: name,
    encodedContentRuleList: String(decoding: encoded, as: UTF8.self)
) { list, error in
    passed = list != nil && error == nil
    if let error { print(error) }
    if passed {
        store.removeContentRuleList(forIdentifier: name) { _ in done = true }
    } else {
        done = true
    }
}
while !done { RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.1)) }
if passed { print("WebKit rule compiled") }
exit(passed ? 0 : 1)
