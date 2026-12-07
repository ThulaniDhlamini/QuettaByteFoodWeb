/* Driver route: you -> shop (leg 1) -> customer drop-off (leg 2), drawn and explained on the map. */
(function () {
    "use strict";

    var COLORS = { toShop: "#f08a24", toCustomer: "#168653" };

    document.querySelectorAll(".delivery").forEach(function (card) {
        var showBtn = card.querySelector(".js-show-route");
        var mapsBtn = card.querySelector(".js-open-maps");
        var el = card.querySelector(".route-map");
        var status = card.querySelector(".route-status");
        var steps = card.querySelector(".route-steps");
        if (!el) { return; }

        var shop = place("pickup");
        var drop = place("drop");
        var pickedUp = el.getAttribute("data-status") === "OUT_FOR_DELIVERY";
        var country = el.getAttribute("data-country") || "za";
        var shopName = el.getAttribute("data-shop") || "the shop";

        function place(prefix) {
            var lat = parseFloat(el.getAttribute("data-" + prefix + "-lat"));
            var lng = parseFloat(el.getAttribute("data-" + prefix + "-lng"));
            return { text: (el.getAttribute(prefix === "pickup" ? "data-pickup" : "data-dropoff") || "").trim(),
                     point: isFinite(lat) && isFinite(lng) ? { latitude: lat, longitude: lng } : null };
        }
        function ref(p) { return p.point ? p.point.latitude + "," + p.point.longitude : p.text; }

        if (mapsBtn) {
            mapsBtn.addEventListener("click", function () {
                var url = "https://www.google.com/maps/dir/?api=1&travelmode=driving&destination="
                    + encodeURIComponent(ref(drop));
                if (!pickedUp && ref(shop)) { url += "&waypoints=" + encodeURIComponent(ref(shop)); }
                window.open(url, "_blank", "noopener");
            });
        }
        if (!showBtn) { return; }

        showBtn.addEventListener("click", function () {
            if (el._routeMap) {
                el.hidden = false;
                if (steps) { steps.hidden = false; }
                window.setTimeout(function () { el._routeMap.invalidateSize(); }, 0);
                return;
            }
            if (!shop.text && !shop.point) { status.textContent = "The shop's address is missing."; return; }
            if (!drop.text && !drop.point) { status.textContent = "The customer's address is missing."; return; }
            showBtn.disabled = true;
            status.textContent = "Locating the stops...";

            Promise.all([locateDriver(), resolve(shop), resolve(drop)]).then(function (r) {
                var me = r[0], shopPt = r[1], dropPt = r[2];
                if (!dropPt) {
                    status.innerHTML = "";
                    status.appendChild(document.createTextNode(
                        "We could not pinpoint the customer's address automatically. "
                        + "Use \"Open in Maps\" to navigate by address, or message the customer for directions."));
                    return;
                }
                if (!shopPt && !pickedUp) {
                    status.textContent = "We could not pinpoint the shop. Showing the route to the customer only.";
                }
                var stops = [];
                var labels = [];
                if (me) { stops.push(me); labels.push("you"); }
                if (!pickedUp && shopPt) { stops.push(shopPt); labels.push("shop"); }
                stops.push(dropPt); labels.push("drop");
                if (stops.length < 2) {
                    status.textContent = "Allow location access to see your route to the customer, or use \"Open in Maps\".";
                    return;
                }
                return route(stops).then(function (res) {
                    draw(me, pickedUp ? null : shopPt, dropPt, res, labels);
                });
            }).catch(function (e) {
                status.textContent = e && e.message ? e.message : "Unable to load the route. Try again shortly.";
            }).then(function () { showBtn.disabled = false; });
        });

        function resolve(p) {
            if (p.point) { return Promise.resolve(p.point); }
            return QBFGeo.find(p.text, country).then(function (pt) { p.point = pt; return pt; });
        }

        function locateDriver() {
            return new Promise(function (resolveLoc) {
                if (!navigator.geolocation) { resolveLoc(null); return; }
                navigator.geolocation.getCurrentPosition(function (pos) {
                    resolveLoc({ latitude: pos.coords.latitude, longitude: pos.coords.longitude });
                }, function () { resolveLoc(null); }, { enableHighAccuracy: true, timeout: 8000, maximumAge: 60000 });
            });
        }

        function route(points) {
            var coords = points.map(function (p) { return p.longitude + "," + p.latitude; }).join(";");
            return fetch("https://router.project-osrm.org/route/v1/driving/" + coords
                + "?overview=full&geometries=geojson&steps=true")
                .then(function (r) {
                    if (!r.ok) { throw new Error("The routing service is unavailable. Try again shortly."); }
                    return r.json();
                }).then(function (res) {
                    if (!res.routes || !res.routes.length) { throw new Error("No driving route was found between these stops."); }
                    return res.routes[0];
                });
        }

        function pin(cls, text) {
            return L.divIcon({ className: "", html: '<div class="pin ' + cls + '"><span>' + text + "</span></div>",
                               iconSize: [34, 34], iconAnchor: [17, 34], popupAnchor: [0, -30] });
        }

        function draw(me, shopPt, dropPt, res, labels) {
            el.hidden = false;
            var map = L.map(el);
            el._routeMap = map;
            L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png",
                { maxZoom: 19, attribution: "&copy; OpenStreetMap contributors" }).addTo(map);

            var bounds = [];
            var legInfo = [];
            res.legs.forEach(function (leg, i) {
                var line = [];
                leg.steps.forEach(function (s) {
                    s.geometry.coordinates.forEach(function (c) { line.push([c[1], c[0]]); });
                });
                var toShop = labels[i + 1] === "shop";
                var color = toShop ? COLORS.toShop : COLORS.toCustomer;
                L.polyline(line, { color: "#ffffff", weight: 12, opacity: 0.95, lineCap: "round" }).addTo(map);
                var colored = L.polyline(line, { color: color, weight: 7, opacity: 1, lineCap: "round" }).addTo(map);
                bounds.push(colored.getBounds());
                legInfo.push({ toShop: toShop, km: leg.distance / 1000, min: Math.max(1, Math.round(leg.duration / 60)) });
            });

            if (me) { L.marker([me.latitude, me.longitude], { icon: pin("pin-me", "You") }).bindPopup("Your location").addTo(map); }
            if (shopPt) { L.marker([shopPt.latitude, shopPt.longitude], { icon: pin("pin-shop", "1") }).bindPopup("Step 1: pick up at " + shopName).addTo(map); }
            L.marker([dropPt.latitude, dropPt.longitude], { icon: pin("pin-drop", shopPt ? "2" : "&#9873;") }).bindPopup("Customer drop-off").addTo(map);

            var all = bounds[0];
            bounds.forEach(function (b) { all = all.extend(b); });
            map.fitBounds(all, { padding: [30, 30] });

            // Written steps under the map
            var totalKm = 0, totalMin = 0, html = "";
            legInfo.forEach(function (l) {
                totalKm += l.km; totalMin += l.min;
                html += '<li class="' + (l.toShop ? "leg-shop" : "leg-drop") + '"><strong>'
                    + (l.toShop ? "Step 1: go to " + escapeHtml(shopName) : (shopPt ? "Step 2: deliver to the customer" : "Deliver to the customer"))
                    + "</strong><span>" + l.km.toFixed(1) + " km &middot; about " + l.min + " min</span></li>";
            });
            if (steps) {
                steps.innerHTML = html + '<li class="leg-total">Total: ' + totalKm.toFixed(1) + " km, about " + totalMin + " min</li>";
                steps.hidden = false;
            }
            status.textContent = pickedUp ? "Route to the customer." : (shopPt ? "Go to the shop first, then to the customer." : "Route to the customer.");
        }
    });

    function escapeHtml(text) {
        return String(text).replace(/[&<>"']/g, function (c) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
        });
    }
}());
