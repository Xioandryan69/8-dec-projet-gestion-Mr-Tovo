document.addEventListener("DOMContentLoaded", () => {
    const root = document.getElementById("chat");
    if (!root) {
        return;
    }
    const log = document.getElementById("chat-log");
    const form = document.getElementById("chat-form");
    const input = document.getElementById("chat-input");
    const send = document.getElementById("chat-send");
    const reset = document.getElementById("chat-reset");
    const urlMessage = root.dataset.urlMessage;
    const urlReset = root.dataset.urlReset;
    let busy = false;

    const scrollToEnd = () => {
        log.scrollTop = log.scrollHeight;
    };

    const removeWelcome = () => {
        document.getElementById("chat-welcome")?.remove();
    };

    const addMessage = (role, text, extraClass) => {
        removeWelcome();
        const wrapper = document.createElement("div");
        wrapper.className = `msg ${role}${extraClass ? ` ${extraClass}` : ""}`;
        const bubble = document.createElement("div");
        bubble.className = "bubble";
        if (role === "assistant" && extraClass !== "error" && window.renderMarkdownContent) {
            window.renderMarkdownContent(bubble, text);
        } else {
            bubble.textContent = text;
        }
        const label = document.createElement("small");
        label.textContent = role === "user" ? "Vous" : "Assistant";
        wrapper.append(bubble, label);
        log.appendChild(wrapper);
        scrollToEnd();
        return wrapper;
    };

    const addTyping = () => {
        removeWelcome();
        const wrapper = document.createElement("div");
        wrapper.className = "msg assistant";
        wrapper.setAttribute("aria-label", "L'assistant écrit");
        const bubble = document.createElement("div");
        bubble.className = "bubble";
        const dots = document.createElement("span");
        dots.className = "typing";
        dots.append(document.createElement("span"), document.createElement("span"), document.createElement("span"));
        bubble.appendChild(dots);
        wrapper.appendChild(bubble);
        log.appendChild(wrapper);
        scrollToEnd();
        return wrapper;
    };

    const setBusy = (value) => {
        busy = value;
        send.disabled = value;
        input.disabled = value;
        if (!value) {
            input.focus();
        }
    };

    const autoresize = () => {
        input.style.height = "auto";
        input.style.height = `${Math.min(input.scrollHeight, 160)}px`;
    };

    const envoyer = async (texte) => {
        const message = texte.trim();
        if (!message || busy) {
            return;
        }
        addMessage("user", message);
        input.value = "";
        autoresize();
        setBusy(true);
        const typing = addTyping();
        try {
            const response = await fetch(urlMessage, {
                method: "POST",
                headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
                body: new URLSearchParams({ message }),
                credentials: "same-origin",
            });
            if (response.redirected || response.status === 401) {
                window.location.href = "/login";
                return;
            }
            let data = {};
            try {
                data = await response.json();
            } catch (error) { /* corps vide ou non JSON */ }
            typing.remove();
            if (response.ok && data.reponse) {
                addMessage("assistant", data.reponse);
            } else {
                addMessage("assistant", data.erreur || "Une erreur est survenue. Réessayez dans un instant.", "error");
            }
        } catch (error) {
            typing.remove();
            addMessage("assistant", "Impossible de joindre le serveur. Vérifiez votre connexion.", "error");
        } finally {
            setBusy(false);
        }
    };

    form.addEventListener("submit", (event) => {
        event.preventDefault();
        envoyer(input.value);
    });

    input.addEventListener("keydown", (event) => {
        if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
            event.preventDefault();
            envoyer(input.value);
        }
    });
    input.addEventListener("input", autoresize);

    document.querySelectorAll("[data-suggestion]").forEach((button) => {
        button.addEventListener("click", () => envoyer(button.dataset.suggestion));
    });

    reset?.addEventListener("click", async () => {
        if (busy) {
            return;
        }
        try {
            await fetch(urlReset, { method: "POST", credentials: "same-origin" });
        } catch (error) { /* la page est rechargée de toute façon */ }
        window.location.reload();
    });

    log.querySelectorAll(".msg.assistant .bubble").forEach((bubble) => {
        if (window.renderMarkdownContent) {
            window.renderMarkdownContent(bubble, bubble.textContent || "");
        }
    });
    scrollToEnd();
    input.focus();
});
