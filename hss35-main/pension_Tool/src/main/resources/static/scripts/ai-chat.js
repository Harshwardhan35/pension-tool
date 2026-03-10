// ai-chat.js

// This function checks the browser's localStorage for a saved JWT.
function getToken() {
  return localStorage.getItem("token") || localStorage.getItem("jwtToken") || "";
}

// As soon as this file loads, it immediately verify if a token exists.
// If the user isn’t logged in, alert them and kick them back to login.html.
(function ensureAuth() {
  if (!getToken()) {
    alert("Please login first.");
    window.location.href = "login.html";
  }
})();

//grab the main UI elements from the page: the chat area, the input box,
// the send button, and a status text label.
const chatArea  = document.getElementById("chatArea");
const promptBox = document.getElementById("prompt");
const sendBtn   = document.getElementById("sendBtn");
const statusEl  = document.getElementById("status");

let isSending = false; // flag so the user can’t spam multiple sends at once 

//UI helpers
// This function adds a new chat bubble to the chat area.
// role = "user"  message appears on one side with "U" avatar.
// role = "ai"  message appears on the other side with "AI" avatar + a copy button.
function addMessage(role, text) {
  const msg = document.createElement("div");
  msg.className = `msg ${role}`;

  const avatar = document.createElement("div");
  avatar.className = "avatar";
  avatar.textContent = role === "user" ? "U" : "AI";

  const bubble = document.createElement("div");
  bubble.className = "bubble";
  bubble.textContent = text;

// If it’s an AI response, add a small “Copy” button so the user
// can quickly copy the answer to their clipboard.
  if (role === "ai") {
    const copyWrap = document.createElement("div");
    copyWrap.className = "mt-1 d-flex justify-content-end";
    const copyBtn = document.createElement("button");
    copyBtn.className = "copy-btn";
    copyBtn.innerHTML = '<i class="bi bi-clipboard"></i> Copy';
    copyBtn.onclick = () => {
      navigator.clipboard.writeText(text);
      copyBtn.innerHTML = '<i class="bi bi-clipboard-check"></i> Copied';
      setTimeout(() => (copyBtn.innerHTML = '<i class="bi bi-clipboard"></i> Copy'), 1200);
    };
    copyWrap.appendChild(copyBtn);
    bubble.appendChild(copyWrap);
  }

  msg.appendChild(avatar);
  msg.appendChild(bubble);
  chatArea.appendChild(msg);
  chatArea.scrollTop = chatArea.scrollHeight;
}

// When sending a message, disable the button, show a spinner, and
// update the status text. Once the reply arrives, reset it back.
function setLoading(loading) {
  isSending = loading;
  sendBtn.disabled = loading;
  statusEl.textContent = loading ? "Thinking..." : "";
  sendBtn.innerHTML = loading
    ? '<span class="d-inline-flex align-items-center gap-2"><span class="spinner-border spinner-border-sm" role="status" aria-hidden="true"></span> Sending</span>'
    : '<span class="d-inline-flex align-items-center gap-1"><i class="bi bi-send"></i><span>Send</span></span>';
}

// Helper so buttons in the UI can pre-fill the prompt box with text.
function usePrompt(text) {
  promptBox.value = text;
  promptBox.focus();
}
window.usePrompt = usePrompt;

// Logout (used by topbar button)
function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("jwtToken");
  window.location.href = "login.html";
}
window.logout = logout;

// --- Keyboard handler ---
// Enter to send, Shift+Enter = newline
function handleKey(e) {
  const isEnter = e.key === "Enter";
  if (!isEnter) return;

  if (e.shiftKey) return; // allow newline

  if (e.ctrlKey || e.metaKey) {
    e.preventDefault();
    sendMessage();
    return;
  }

  // plain Enter
  e.preventDefault();
  sendMessage();
}
window.handleKey = handleKey;

//Core: send message to backend/OpenAI 
// 1. It takes the user’s input.
// 2. Shows the message immediately in the chat window.
// 3. Sends it to the backend (/api/chat/ask) with the JWT token.
// 4. Handles the reply, error messages, or expired token.
async function sendMessage() {
  if (isSending) return;

  const message = promptBox.value.trim();
  if (!message) return;

  const token = getToken();
  if (!token) {
    alert("Please login first.");
    window.location.href = "login.html";
    return;
  }

  addMessage("user", message);
  promptBox.value = "";
  setLoading(true);

  try {
    const res = await fetch("/api/chat/ask", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${token}`,
      },
      body: JSON.stringify({ message }),
    });

    const text = await res.text();

    if (res.status === 401 || res.status === 403) {
      addMessage("ai", "Your session expired or is invalid. Please log in again.");
      setTimeout(() => {
        logout();
      }, 800);
      return;
    }

    if (!res.ok) {
      // Show backend error text (from improved ChatService)
      addMessage(
        "ai",
        `Sorry, I couldn’t process that.\nStatus: ${res.status} ${res.statusText}\n\n${text || "No error body."}`
      );
    } else {
      addMessage("ai", text || "No response text.");
    }
  } catch (err) {
    addMessage("ai", "Network error. Please check your connection and try again.");
  } finally {
    setLoading(false);
  }
}
window.sendMessage = sendMessage;
