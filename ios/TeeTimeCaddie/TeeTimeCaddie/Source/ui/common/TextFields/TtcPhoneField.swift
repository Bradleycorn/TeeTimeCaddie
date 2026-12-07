import SwiftUI
import TeeTimeCaddieKit

/// A ``TtcTextField`` for a phone number: shows it grouped as "(502) 555-1234" while the caller
/// holds and receives only its digits.
///
/// The field rewrites its text as it is typed, so it also puts the cursor back where the person
/// was editing; `formatPhoneEdit` in the SDK decides both. Without that, an edit in the middle of a
/// number throws the cursor to the end, and backspace just after a separator does nothing.
///
/// The text is held here rather than derived from `digits` through a `Binding` that formats on
/// `get`: while a `TextField` is being typed into, SwiftUI keeps its own buffer and ignores a
/// binding whose `get` returns something other than what was typed. Writing the formatted text back
/// from `onChange` is what updates the field. Android separates display from value with
/// `PhoneVisualTransformation` instead.
struct TtcPhoneField: View {
    @State private var text = ""
    @State private var selection: TextSelection?

    private let label: String
    private let digits: String
    private let onDigitsChange: (String) -> Void
    private let leadingIcon: ImageSource?
    private let placeholder: String?
    private let hint: String?
    private let error: String?
    private let focused: FocusState<Bool>.Binding?

    /// - Parameters:
    ///   - digits: The number as digits only. The field follows it when it changes from outside,
    ///     such as a form clearing.
    ///   - onDigitsChange: Called with the digits only, at most `PHONE_NUMBER_LENGTH` of them.
    init(
        _ label: String,
        digits: String,
        onDigitsChange: @escaping (String) -> Void,
        leadingIcon: ImageSource? = nil,
        placeholder: String? = nil,
        hint: String? = nil,
        error: String? = nil,
        focused: FocusState<Bool>.Binding? = nil
    ) {
        self.label = label
        self.digits = digits
        self.onDigitsChange = onDigitsChange
        self.leadingIcon = leadingIcon
        self.placeholder = placeholder
        self.hint = hint
        self.error = error
        self.focused = focused
    }

    var body: some View {
        TtcTextField(
            label,
            text: $text,
            selection: $selection,
            leadingIcon: leadingIcon,
            placeholder: placeholder,
            hint: hint,
            error: error,
            keyboardType: .phonePad,
            textContentType: .telephoneNumber,
            focused: focused
        )
        .onChange(of: text) { previous, edited in
            onEdit(from: previous, to: edited)
        }
        .onChange(of: digits) { _, digits in
            if text.toPhoneDigits() != digits { text = digits.formattedPhoneNumber }
        }
        .onAppear {
            if text.isEmpty && !digits.isEmpty { text = digits.formattedPhoneNumber }
        }
    }

    private func onEdit(from previous: String, to edited: String) {
        // Text that is already formatted needs no rewrite, and its cursor is where the person put
        // it. That includes the field's own rewrite arriving back here.
        if edited != edited.formattedPhoneNumber {
            let edit = formatPhoneEdit(previous: previous, edited: edited, cursor: Int32(cursorOffset(in: edited)))
            text = edit.text
            selection = TextSelection(insertionPoint: String.Index(utf16Offset: Int(edit.cursor), in: edit.text))
            return
        }

        let typedDigits = edited.toPhoneDigits()
        if typedDigits != digits { onDigitsChange(typedDigits) }
    }

    /// The cursor's position in `text` as a UTF-16 offset, the unit `formatPhoneEdit` counts in.
    /// The end of the text when the field reports no cursor.
    private func cursorOffset(in text: String) -> Int {
        guard case let .selection(range)? = selection?.indices else { return text.utf16.count }
        return min(range.upperBound.utf16Offset(in: text), text.utf16.count)
    }
}

// MARK: - Previews

#Preview("Light") {
    TeeTimeCaddieTheme {
        TtcPhoneFieldPreviews()
    }
}

#Preview("Dark") {
    TeeTimeCaddieTheme {
        TtcPhoneFieldPreviews()
    }
    .preferredColorScheme(.dark)
}

fileprivate struct TtcPhoneFieldPreviews: View {
    @State private var empty = ""
    @State private var full = "5025551234"

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            TtcPhoneField(
                "Mobile number",
                digits: empty,
                onDigitsChange: { empty = $0 },
                leadingIcon: .symbol(.phone),
                placeholder: "(415) 555-0123"
            )
            TtcPhoneField(
                "Mobile number",
                digits: full,
                onDigitsChange: { full = $0 },
                leadingIcon: .symbol(.phone),
                error: "Already linked to another account"
            )
        }
        .padding()
    }
}
