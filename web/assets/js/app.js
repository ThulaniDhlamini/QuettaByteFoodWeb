(function () {
    "use strict";

    // Mobile navigation toggle
    var toggle = document.getElementById("navToggle");
    var nav = document.getElementById("mainNav");
    if (toggle && nav) {
        toggle.addEventListener("click", function () {
            var open = nav.classList.toggle("open");
            toggle.setAttribute("aria-expanded", open ? "true" : "false");
        });
    }

    // Confirm dangerous actions: <form data-confirm="Are you sure?">
    document.addEventListener("submit", function (event) {
        var message = event.target.getAttribute && event.target.getAttribute("data-confirm");
        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });

    // Stop double submits: disable the submit button after the first click.
    document.addEventListener("submit", function (event) {
        if (event.defaultPrevented) { return; }
        var buttons = event.target.querySelectorAll("button[type=submit]:not([data-keep])");
        window.setTimeout(function () {
            buttons.forEach(function (b) { b.disabled = true; });
        }, 0);
    });
    // Re-enable when coming back with the browser's back button.
    window.addEventListener("pageshow", function (e) {
        if (e.persisted) {
            document.querySelectorAll("button[type=submit]").forEach(function (b) { b.disabled = false; });
        }
    });

    // A menu photo that fails to load falls back to the plate icon.
    document.addEventListener("error", function (event) {
        var img = event.target;
        if (img && img.tagName === "IMG" && img.closest(".thumb")) {
            var span = document.createElement("span");
            span.setAttribute("aria-hidden", "true");
            span.textContent = "\uD83C\uDF7D\uFE0F";
            img.replaceWith(span);
        }
    }, true);

    // Checkout: show the date picker only when "Choose a time" is selected.
    var scheduleInput = document.getElementById("scheduledFor");
    var scheduleBox = document.getElementById("scheduleBox");
    if (scheduleInput && scheduleBox) {
        var minHint = document.getElementById("minHint");
        if (minHint && scheduleInput.min) { minHint.textContent = scheduleInput.min.replace("T", " at "); }
        var sync = function () {
            var chosen = document.querySelector("input[name=deliveryOption]:checked");
            var scheduled = chosen && chosen.value === "scheduled";
            scheduleBox.hidden = !scheduled;
            scheduleInput.disabled = !scheduled;
            scheduleInput.required = scheduled;
            if (scheduled && !scheduleInput.value) { scheduleInput.value = scheduleInput.min; }
        };
        document.querySelectorAll("input[name=deliveryOption]").forEach(function (r) { r.addEventListener("change", sync); });
        sync();
    }

    // Chat: Enter sends (Shift+Enter makes a new line), keep the newest message in view.
    var thread = document.getElementById("thread");
    document.querySelectorAll("textarea[data-submit-on-enter]").forEach(function (area) {
        area.addEventListener("keydown", function (e) {
            if (e.key === "Enter" && !e.shiftKey && !e.isComposing) {
                e.preventDefault();
                if (area.value.trim() && area.form.reportValidity()) { area.form.requestSubmit ? area.form.requestSubmit() : area.form.submit(); }
            }
        });
    });
    if (thread) {
        thread.scrollTop = thread.scrollHeight;
        window.setInterval(function () {
            if (document.hidden) { return; }
            fetch(window.location.pathname + window.location.search, { credentials: "same-origin" })
                .then(function (r) { return r.ok ? r.text() : null; })
                .then(function (text) {
                    if (!text) { return; }
                    var doc = new DOMParser().parseFromString(text, "text/html");
                    var fresh = doc.getElementById("thread");
                    if (fresh && fresh.innerHTML !== thread.innerHTML) {
                        var atBottom = thread.scrollHeight - thread.scrollTop - thread.clientHeight < 60;
                        thread.innerHTML = fresh.innerHTML;
                        if (atBottom) { thread.scrollTop = thread.scrollHeight; }
                    }
                }).catch(function () { /* try again next time */ });
        }, 8000);
    }

    // Notification badge refreshes itself.
    var bell = document.getElementById("notifLink");
    var badge = document.getElementById("notifBadge");
    if (bell && badge) {
        window.setInterval(function () {
            if (document.hidden) { return; }
            fetch(bell.getAttribute("data-url"), { credentials: "same-origin" })
                .then(function (r) { return r.ok ? r.text() : "0"; })
                .then(function (text) {
                    var n = parseInt(text, 10) || 0;
                    badge.textContent = n;
                    badge.hidden = n <= 0;
                }).catch(function () { /* ignore */ });
        }, 20000);
    }

    // Success messages fade away on their own; errors stay.
    document.querySelectorAll(".alert-success").forEach(function (el) {
        window.setTimeout(function () {
            el.style.transition = "opacity .5s";
            el.style.opacity = "0";
            window.setTimeout(function () { el.style.display = "none"; }, 500);
        }, 6000);
    });
})();
