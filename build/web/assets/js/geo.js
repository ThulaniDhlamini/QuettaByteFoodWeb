/* Shared geocoding helpers (OpenStreetMap Nominatim, Photon as a fallback). */
window.QBFGeo = (function () {
    "use strict";

    var cache = {};
    var lastRequest = 0;
    var queue = Promise.resolve();

    /** Runs Nominatim calls one at a time, at least 1.1 s apart (their usage policy). */
    function nominatim(query, country) {
        var job = queue.then(function () {
            var wait = Math.max(0, lastRequest + 1100 - Date.now());
            return new Promise(function (resolve) { window.setTimeout(resolve, wait); });
        }).then(function () {
            lastRequest = Date.now();
            var url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q="
                + encodeURIComponent(query) + (country ? "&countrycodes=" + encodeURIComponent(country) : "");
            return fetch(url, { headers: { "Accept": "application/json" } });
        }).then(function (r) { return r.ok ? r.json() : []; })
          .then(function (rows) {
              return rows.length ? { latitude: Number(rows[0].lat), longitude: Number(rows[0].lon) } : null;
          }).catch(function () { return null; });
        queue = job;
        return job;
    }

    function photon(query) {
        return fetch("https://photon.komoot.io/api/?limit=1&q=" + encodeURIComponent(query),
                { headers: { "Accept": "application/json" } })
            .then(function (r) { return r.ok ? r.json() : null; })
            .then(function (res) {
                var f = res && res.features && res.features[0];
                return f && f.geometry && f.geometry.coordinates
                    ? { longitude: Number(f.geometry.coordinates[0]), latitude: Number(f.geometry.coordinates[1]) }
                    : null;
            }).catch(function () { return null; });
    }

    /** "12 Main St, Brooklyn, Pretoria, 0181" becomes a list of progressively looser searches. */
    function candidates(address) {
        var parts = address.split(",").map(function (p) { return p.trim(); }).filter(Boolean);
        var list = [parts.join(", ")];
        var last = parts[parts.length - 1] || "";
        var core = /^\d{3,5}$/.test(last) ? parts.slice(0, -1) : parts.slice();
        var city = core[core.length - 1] || "";
        list.push(core.join(", "));
        if (core.length >= 2) { list.push(core[0] + ", " + city); }
        if (core.length >= 3) { list.push(core[1] + ", " + city); }
        if (city) { list.push(city); }
        var seen = {};
        return list.filter(function (q) {
            var k = q.toLowerCase();
            if (!q || seen[k]) { return false; }
            seen[k] = true;
            return true;
        });
    }

    /** Resolves to {latitude, longitude} or null. Tries each looser search in turn. */
    function find(address, country) {
        var key = (country || "") + "|" + address.toLowerCase();
        if (cache[key]) { return Promise.resolve(cache[key]); }
        var list = candidates(address);
        var index = 0;
        function next() {
            if (index >= list.length) { return Promise.resolve(null); }
            var query = list[index++];
            return nominatim(query, country).then(function (point) {
                return point || photon(query);
            }).then(function (point) {
                if (point) { cache[key] = point; return point; }
                return next();
            });
        }
        return next();
    }

    function search(query, country) {
        var url = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=6&q="
            + encodeURIComponent(query) + (country ? "&countrycodes=" + encodeURIComponent(country) : "");
        return fetch(url, { headers: { "Accept": "application/json" } })
            .then(function (r) { return r.ok ? r.json() : []; })
            .catch(function () { return []; });
    }

    function first(address, keys) {
        for (var i = 0; i < keys.length; i += 1) {
            if (address[keys[i]]) { return address[keys[i]]; }
        }
        return "";
    }

    /** Turns a Nominatim "address" object into the fields our forms use. */
    function toFields(address, fallbackName) {
        var road = first(address, ["road", "pedestrian", "residential", "footway", "path"]);
        var number = address.house_number || "";
        var street = number && road ? number + " " + road : (road || number || fallbackName || "");
        return {
            streetAddress: street,
            suburb: first(address, ["suburb", "neighbourhood", "city_district", "district"]),
            city: first(address, ["city", "town", "village", "municipality", "county"]),
            postalCode: address.postcode || ""
        };
    }

    return { find: find, search: search, toFields: toFields };
}());
