import SwiftUI

struct ChatMessage: Identifiable {
    let id = UUID()
    let text: String
    let isUser: Bool
}

struct ChatRequest: Codable {
    let message: String
    let conversation_id: String
}

struct ChatResponse: Codable {
    let reply: String
}

struct ContentView: View {
    @AppStorage("binxServerURL") private var serverURL = ""
    @State private var draft = ""
    @State private var isSending = false
    @State private var showSettings = false
    @State private var settingsDraft = ""
    @State private var messages = [
        ChatMessage(text: "Hello! I'm Binx AI. Ask me a question.", isUser: false)
    ]
    @State private var conversationID = "ios-" + UUID().uuidString

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                ScrollViewReader { proxy in
                    ScrollView {
                        LazyVStack(alignment: .leading, spacing: 12) {
                            ForEach(messages) { message in
                                HStack {
                                    if message.isUser { Spacer(minLength: 48) }
                                    Text(message.text)
                                        .foregroundStyle(message.isUser ? .white : Color(red: 0.93, green: 0.95, blue: 1))
                                        .padding(.horizontal, 14)
                                        .padding(.vertical, 10)
                                        .background(message.isUser ? Color(red: 0.42, green: 0.39, blue: 1) : Color(red: 0.10, green: 0.14, blue: 0.25))
                                        .clipShape(RoundedRectangle(cornerRadius: 16))
                                    if !message.isUser { Spacer(minLength: 48) }
                                }
                                .id(message.id)
                            }
                        }
                        .padding()
                    }
                    .onChange(of: messages.count) { _ in
                        if let last = messages.last {
                            proxy.scrollTo(last.id, anchor: .bottom)
                        }
                    }
                }

                HStack(spacing: 8) {
                    TextField("Ask Binx anything...", text: $draft)
                        .textFieldStyle(.plain)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 12)
                        .background(Color(red: 0.10, green: 0.14, blue: 0.25))
                        .foregroundStyle(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        .submitLabel(.send)
                        .onSubmit(send)

                    Button(action: send) {
                        if isSending {
                            ProgressView()
                                .tint(.white)
                        } else {
                            Text("Send")
                        }
                    }
                    .disabled(draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || isSending)
                    .buttonStyle(.borderedProminent)
                    .tint(Color(red: 0.42, green: 0.39, blue: 1))
                }
                .padding(.horizontal)
                .padding(.top, 10)
                .padding(.bottom, 12)
                .background(Color(red: 0.067, green: 0.095, blue: 0.169))
            }
            .background(Color(red: 0.035, green: 0.055, blue: 0.102))
            .navigationTitle("Binx AI")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Server") {
                        settingsDraft = serverURL
                        showSettings = true
                    }
                }
            }
            .sheet(isPresented: $showSettings) {
                NavigationStack {
                    Form {
                        Section("FastAPI server") {
                            TextField("https://server.example.com", text: $settingsDraft)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                                .keyboardType(.URL)
                        }
                        Text("Enter the server base URL, including HTTPS. Do not include /chat.")
                            .foregroundStyle(.secondary)
                    }
                    .navigationTitle("Server")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .confirmationAction) {
                            Button("Save") {
                                serverURL = settingsDraft
                                    .trimmingCharacters(in: .whitespacesAndNewlines)
                                    .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
                                showSettings = false
                            }
                        }
                        ToolbarItem(placement: .cancellationAction) {
                            Button("Cancel") { showSettings = false }
                        }
                    }
                }
                .presentationDetents([.medium])
            }
        }
        .tint(.white)
        .preferredColorScheme(.dark)
    }

    private func send() {
        let text = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty, !isSending else { return }

        draft = ""
        messages.append(ChatMessage(text: text, isUser: true))

        let baseURL = serverURL.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !baseURL.isEmpty,
              var urlComponents = URLComponents(string: baseURL) else {
            messages.append(ChatMessage(text: "Set a server URL in the Server menu.", isUser: false))
            return
        }
        let basePath = urlComponents.path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        urlComponents.path = basePath.isEmpty ? "/chat" : "/\(basePath)/chat"
        guard let url = urlComponents.url else { return }

        isSending = true
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.timeoutInterval = 30

        do {
            request.httpBody = try JSONEncoder().encode(
                ChatRequest(message: text, conversation_id: conversationID)
            )
        } catch {
            isSending = false
            messages.append(ChatMessage(text: "Could not prepare the request.", isUser: false))
            return
        }

        URLSession.shared.dataTask(with: request) { data, response, error in
            DispatchQueue.main.async {
                isSending = false
            }

            if let error {
                DispatchQueue.main.async {
                    messages.append(ChatMessage(text: "Could not reach the Binx AI server: \(error.localizedDescription)", isUser: false))
                }
                return
            }

            guard let httpResponse = response as? HTTPURLResponse,
                  (200...299).contains(httpResponse.statusCode),
                  let data,
                  let chatResponse = try? JSONDecoder().decode(ChatResponse.self, from: data) else {
                DispatchQueue.main.async {
                    messages.append(ChatMessage(text: "The server returned an unexpected response.", isUser: false))
                }
                return
            }

            DispatchQueue.main.async {
                messages.append(ChatMessage(text: chatResponse.reply, isUser: false))
            }
        }.resume()
    }
}

#Preview {
    ContentView()
}
