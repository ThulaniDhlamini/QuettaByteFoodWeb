/* Address picker: search as you type, or use the current location.
   Works inside any form that has name="streetAddress", "city" and hidden "latitude"/"longitude". */
(function () {
    "use strict";

    document.querySelectorAll(".address-picker").forEach(initPicker);
    document.querySelectorAll(".location-panel:not(.address-picker) .js-locate").forEach(function (b) {
        b.addEventListener("click", function () { locateOnly(b); });
    });

    function initPicker(panel) {
        var form = panel.closest("form");
        var country = panel.getAttribute("data-country") || "za";
        var input = panel.querySelector(".js-address-search");
        var list = panel.querySelector(".search-results");
        var status = panel.querySelector(".location-status");
        var map = panel.querySelector(".location-map");
        var locate = panel.querySelector(".js-locate");
        var timer = null;
        var token = 0;

        function field(name) { return form.elements.namedItem(name); }
        function setValue(name, value) { var f = field(name); if (f) { f.value = value || ""; } }

        function applyPlace(fields, lat, lon, label) {
            ["streetAddress", "suburb", "city", "postalCode"].forEach(function (n) { setValue(n, fields[n]); });
            var labelField = field("addressLabel");
            if (labelField && !labelField.value && label) { labelField.value = label; }
            setValue("latitude", Number(lat).toFixed(6));
            setValue("longitude", Number(lon).toFixed(6));
            showMap(lat, lon);
            status.textContent = fields.streetAddress && fields.city
                ? "Address filled in. Check the details, then save."
                : "We filled in what we could. Please complete the street address and city.";
        }

        function showMap(lat, lon) {
            if (!map) { return; }
            var d = 0.004;
            map.src = "https://www.openstreetmap.org/export/embed.html?bbox="
                + [lon - d, lat - d, lon + d, lat + d].join("%2C") + "&layer=mapnik&marker="
                + encodeURIComponent(lat + "," + lon);
            map.hidden = false;
        }

        // Editing the address by hand makes any earlier map position unreliable.
        ["streetAddress", "suburb", "city"].forEach(function (n) {
            var f = field(n);
            if (f) {
                f.addEventListener("input", function () { setValue("latitude", ""); setValue("longitude", ""); });
            }
        });

        function hideList() { list.hidden = true; list.innerHTML = ""; }

        if (input) {
            input.addEventListener("input", function () {
                window.clearTimeout(timer);
                var q = input.value.trim();
                if (q.length < 3) { hideList(); return; }
                timer = window.setTimeout(function () {
                    var mine = ++token;
                    status.textContent = "Searching...";
                    QBFGeo.search(q, country).then(function (rows) {
                        if (mine !== token) { return; }
                        list.innerHTML = "";
                        if (!rows.length) {
                            status.textContent = "No matches yet. Try adding the suburb or city, or fill the fields below by hand.";
                            hideList();
                            return;
                        }
                        status.textContent = "Pick your address from the list.";
                        rows.forEach(function (row) {
                            var li = document.createElement("li");
                            var btn = document.createElement("button");
                            btn.type = "button";
                            btn.textContent = row.display_name;
                            btn.addEventListener("click", function () {
                                var fields = QBFGeo.toFields(row.address || {}, row.name);
                                applyPlace(fields, Number(row.lat), Number(row.lon), row.name || "");
                                input.value = row.display_name;
                                hideList();
                            });
                            li.appendChild(btn);
                            list.appendChild(li);
                        });
                        list.hidden = false;
                    });
                }, 450);
            });
            input.addEventListener("keydown", function (e) { if (e.key === "Escape") { hideList(); } });
        }

        if (locate) {
            locate.addEventListener("click", function () {
                if (!navigator.geolocation) { status.textContent = "Location is not supported by this browser."; return; }
                locate.disabled = true;
                status.textContent = "Finding your location...";
                navigator.geolocation.getCurrentPosition(function (pos) {
                    var lat = pos.coords.latitude, lon = pos.coords.longitude;
                    showMap(lat, lon);
                    status.textContent = "Location found. Looking up the address...";
                    fetch("https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&zoom=18&lat="
                        + encodeURIComponent(lat) + "&lon=" + encodeURIComponent(lon),
                        { headers: { "Accept": "application/json" } })
                        .then(function (r) { if (!r.ok) { throw new Error(); } return r.json(); })
                        .then(function (res) { applyPlace(QBFGeo.toFields(res.address || {}, ""), lat, lon, "Current location"); })
                        .catch(function () {
                            setValue("latitude", lat.toFixed(6)); setValue("longitude", lon.toFixed(6));
                            status.textContent = "We found you on the map but could not read the street. Please type the address.";
                        }).then(function () { locate.disabled = false; });
                }, function (err) {
                    var m = { 1: "Location permission was denied. Allow it in your browser settings, or search for your address instead.",
                              2: "Your location is unavailable right now. Try searching for your address instead.",
                              3: "Finding your location timed out. Please try again." };
                    status.textContent = m[err.code] || "Unable to find your location.";
                    locate.disabled = false;
                }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 });
            });
        }

        // Saving without picking from the list: look the address up first so routes work later.
        form.addEventListener("submit", function (event) {
            if (form.getAttribute("data-geocoded") === "1") { return; }
            var lat = field("latitude"), street = field("streetAddress"), city = field("city");
            if (!lat || lat.value || !street || !city || !street.value.trim() || !city.value.trim()) { return; }
            event.preventDefault();
            status.textContent = "Checking the address on the map...";
            var parts = [street.value, field("suburb") && field("suburb").value, city.value,
                         field("postalCode") && field("postalCode").value];
            QBFGeo.find(parts.filter(function (p) { return p && p.trim(); }).join(", "), country).then(function (pt) {
                if (pt) { setValue("latitude", pt.latitude.toFixed(6)); setValue("longitude", pt.longitude.toFixed(6)); }
            }).catch(function () { /* save anyway */ }).then(function () {
                form.setAttribute("data-geocoded", "1");
                form.submit();
            });
        });
    }

    /** Driver "locate me": just shows the position on a map. */
    function locateOnly(button) {
        var panel = button.closest(".location-panel");
        var status = panel.querySelector(".location-status");
        var map = panel.querySelector(".location-map");
        if (!navigator.geolocation) { status.textContent = "Location is not supported by this browser."; return; }
        button.disabled = true;
        status.textContent = "Finding your location...";
        navigator.geolocation.getCurrentPosition(function (pos) {
            var lat = pos.coords.latitude, lon = pos.coords.longitude, d = 0.01;
            map.src = "https://www.openstreetmap.org/export/embed.html?bbox="
                + [lon - d, lat - d, lon + d, lat + d].join("%2C") + "&layer=mapnik&marker="
                + encodeURIComponent(lat + "," + lon);
            map.hidden = false;
            status.textContent = "Current position: " + lat.toFixed(5) + ", " + lon.toFixed(5);
            button.disabled = false;
        }, function (err) {
            var m = { 1: "Location permission was denied. Allow access in your browser settings and try again.",
                      2: "Your location is unavailable right now.", 3: "Finding your location timed out." };
            status.textContent = m[err.code] || "Unable to find your location.";
            button.disabled = false;
        }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 });
    }
}());
