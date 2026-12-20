const form = document.getElementById("loginForm");
const errorBox = document.getElementById("loginError");

async function checkSession() {
    try {
        const res = await fetch("/api/auth/me", { credentials: "include" });
        if (res.ok) {
            location.replace("/index.html");
        }
    } catch (err) {
        // stay on login page
    }
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    errorBox.hidden = true;
    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;
    if (!username) {
        showError("请输入用户名");
        return;
    }
    if (!password) {
        showError("请输入密码");
        return;
    }
    try {
        const res = await fetch("/api/auth/login", {
            method: "POST",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ username, password })
        });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            showError(data.message || "登录失败");
            return;
        }
        location.replace("/index.html");
    } catch (err) {
        showError("无法连接服务器，请确认系统已启动");
    }
});

function showError(message) {
    errorBox.hidden = false;
    errorBox.textContent = message;
}

checkSession();
