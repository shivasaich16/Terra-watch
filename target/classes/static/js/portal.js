
(function () {
    'use strict';

    const mapDiv = document.getElementById('map');

    if (!mapDiv || typeof L === 'undefined') {
        console.error('Map container or Leaflet unavailable.');
        return;
    }

    if (mapDiv.dataset.mapInitialized === 'true') return;
    mapDiv.dataset.mapInitialized = 'true';

    // =====================================================
    // MAP INITIALIZATION
    // =====================================================

    const WARANGAL = [17.9689, 79.5941];

    const map = L.map(mapDiv, {
        center: WARANGAL,
        zoom: 13,
        minZoom: 3,
        maxZoom: 19,
        zoomControl: false
    });

    L.control.zoom({
        position: 'bottomright'
    }).addTo(map);

    // =====================================================
    // MAP BASE LAYERS
    // =====================================================

    const satellite = L.tileLayer(
        'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
        {
            maxZoom: 19,
            attribution: 'Tiles © Esri, Maxar, Earthstar Geographics'
        }
    );

    const street = L.tileLayer(
        'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
        {
            maxZoom: 19,
            attribution: '© OpenStreetMap contributors'
        }
    );

    const labels = L.tileLayer(
        'https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}',
        {
            maxZoom: 19,
            attribution: 'Labels © Esri'
        }
    );

    const hybrid = L.layerGroup([
        satellite,
        labels
    ]);

    satellite.addTo(map);

    // =====================================================
    // MARKER LAYERS
    // =====================================================

    const scannedMarkers = L.layerGroup().addTo(map);

    const registeredMarkers = L.layerGroup().addTo(map);

    const unregisteredMarkers = L.layerGroup().addTo(map);

    const incidentMarkers = L.layerGroup();

    const rescueMarkers = L.layerGroup();

    const hospitalMarkers = L.layerGroup();

    // =====================================================
    // SAFE HTML
    // =====================================================

    function escapeHtml(value) {
        return String(value ?? '').replace(/[&<>"']/g, char => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#039;'
        })[char]);
    }

    // =====================================================
    // COORDINATE VALIDATION
    // =====================================================

    function validCoordinates(village) {
        const lat = Number(village.latitude);
        const lng = Number(village.longitude);

        return Number.isFinite(lat) &&
            Number.isFinite(lng) &&
            lat >= -90 && lat <= 90 &&
            lng >= -180 && lng <= 180;
    }

    // =====================================================
    // REGISTERED VILLAGES
    // GREEN MARKERS
    // =====================================================

    function addRegisteredVillage(village) {

        if (!validCoordinates(village)) {
            console.warn('Invalid registered village:', village);
            return;
        }

        const lat = Number(village.latitude);
        const lng = Number(village.longitude);

        const marker = L.circleMarker(
            [lat, lng],
            {
                radius: 9,
                color: '#ffffff',
                weight: 2,
                fillColor: '#22c55e',
                fillOpacity: 1
            }
        );

        marker.bindPopup(`
            <div style="min-width:200px">

                <strong style="color:#16a34a">
                    REGISTERED VILLAGE
                </strong>

                <hr>

                <strong>${escapeHtml(village.name)}</strong>

                <br>Census Code:
                ${escapeHtml(village.censusCode)}

                <br>District:
                ${escapeHtml(village.district)}

                <br>Population:
                ${escapeHtml(village.estimatedPopulation)}

                <br>Boundary:
                ${escapeHtml(village.boundaryRadiusKm)} km

                <br>Latitude:
                ${escapeHtml(village.latitude)}

                <br>Longitude:
                ${escapeHtml(village.longitude)}

            </div>
        `);

        registeredMarkers.addLayer(marker);
    }

    // =====================================================
    // UNREGISTERED VILLAGES
    // RED MARKERS
    // =====================================================

    function addUnregisteredVillage(village) {

        if (!validCoordinates(village)) {
            console.warn('Invalid unregistered village:', village);
            return;
        }

        const lat = Number(village.latitude);
        const lng = Number(village.longitude);

        const marker = L.circleMarker(
            [lat, lng],
            {
                radius: 10,
                color: '#ffffff',
                weight: 2,
                fillColor: '#ef4444',
                fillOpacity: 1
            }
        );

        marker.bindPopup(`
            <div style="min-width:200px">

                <strong style="color:#dc2626">
                    UNREGISTERED VILLAGE
                </strong>

                <hr>

                <strong>
                    ${escapeHtml(village.provisionalName)}
                </strong>

                <br>Detection Code:
                ${escapeHtml(village.detectionCode)}

                <br>Nearest Registered:
                ${escapeHtml(village.nearestRegisteredName || 'Unknown')}

                <br>Distance:
                ${escapeHtml(village.distanceFromNearestKm ?? 'N/A')} km

                <br>Households:
                ${escapeHtml(village.estimatedHouseholds)}

                <br>Status:
                ${escapeHtml(village.verificationStatus)}

                <br>Source:
                ${escapeHtml(village.source)}

            </div>
        `);

        unregisteredMarkers.addLayer(marker);
    }

    // =====================================================
    // FIT ALL VILLAGES ON MAP
    // =====================================================

    let hasFittedVillageMarkers = false;

    function fitAllVillageMarkers() {

        const allMarkers = [
            ...registeredMarkers.getLayers(),
            ...unregisteredMarkers.getLayers()
        ];

        if (allMarkers.length === 0) {
            alert('No village markers are available.');
            return;
        }

        const bounds = L.featureGroup(allMarkers).getBounds();

        if (!bounds.isValid()) {
            alert('Village coordinates are invalid.');
            return;
        }

        map.fitBounds(bounds, {
            padding: [55, 55],
            maxZoom: 11,
            animate: true
        });

        hasFittedVillageMarkers = true;
    }

    // =====================================================
    // LOAD VILLAGE DATA FROM SPRING BOOT APIs
    // =====================================================

    let villageLoadInProgress = false;

    async function loadVillageMarkers() {

        if (villageLoadInProgress) return;

        villageLoadInProgress = true;

        try {

            const [
                registeredResponse,
                unregisteredResponse
            ] = await Promise.all([

                fetch('/api/registered-villages', {
                    credentials: 'same-origin'
                }),

                fetch('/api/villages', {
                    credentials: 'same-origin'
                })

            ]);

            if (!registeredResponse.ok) {
                throw new Error(
                    `Registered API returned ${registeredResponse.status}`
                );
            }

            if (!unregisteredResponse.ok) {
                throw new Error(
                    `Unregistered API returned ${unregisteredResponse.status}`
                );
            }

            const registered = await registeredResponse.json();

            const unregistered = await unregisteredResponse.json();

            if (
                !Array.isArray(registered) ||
                !Array.isArray(unregistered)
            ) {
                throw new Error('Unexpected village API response.');
            }

            // Clear previous markers before refreshing.

            registeredMarkers.clearLayers();

            unregisteredMarkers.clearLayers();

            // Add registered village markers.

            registered.forEach(addRegisteredVillage);

            // Add unregistered village markers.

            unregistered.forEach(addUnregisteredVillage);

            console.info('Village records loaded:', {
                registered: registered.length,
                unregistered: unregistered.length
            });

            // Automatically zoom to all villages on first successful load.

            if (
                !hasFittedVillageMarkers &&
                (
                    registeredMarkers.getLayers().length > 0 ||
                    unregisteredMarkers.getLayers().length > 0
                )
            ) {
                fitAllVillageMarkers();
            }

        } catch (error) {

            console.error('Village loading failed:', error);

        } finally {

            villageLoadInProgress = false;

        }
    }

    // Initial load.

    loadVillageMarkers();

    // Refresh village information every 60 seconds.

    setInterval(loadVillageMarkers, 60000);

    // =====================================================
    // LAYER SELECTOR
    // =====================================================

    L.control.layers(
        {
            'Satellite': satellite,
            'Street Map': street,
            'Hybrid': hybrid
        },
        {
            'Registered Villages': registeredMarkers,
            'Unregistered Villages': unregisteredMarkers,
            'Scanned Locations': scannedMarkers,
            'Incidents': incidentMarkers,
            'Rescue Teams': rescueMarkers,
            'Hospitals': hospitalMarkers
        },
        {
            position: 'topright',
            collapsed: false
        }
    ).addTo(map);

    // =====================================================
    // FIT VILLAGES BUTTON
    // =====================================================

    const FitVillagesControl = L.Control.extend({

        options: {
            position: 'topleft'
        },

        onAdd: function () {

            const button = L.DomUtil.create(
                'button',
                'tw-fit-villages'
            );

            button.type = 'button';

            button.textContent = '◎ Fit All Villages';

            button.style.cssText = `
                background:#172554;
                color:white;
                padding:10px 13px;
                margin-top:8px;
                border:0;
                border-radius:7px;
                cursor:pointer;
                font-weight:600;
                box-shadow:0 2px 7px rgba(0,0,0,.25);
            `;

            button.title = 'Zoom to registered and unregistered villages';

            L.DomEvent.disableClickPropagation(button);

            L.DomEvent.on(button, 'click', function () {

                fitAllVillageMarkers();

            });

            return button;
        }
    });

    map.addControl(new FitVillagesControl());

    // =====================================================
    // SCANNED LOCATION MARKERS
    // =====================================================

    function addScanMarker(lat, lng, title) {

        return L.circleMarker(
            [lat, lng],
            {
                radius: 10,
                color: '#ffffff',
                weight: 3,
                fillColor: '#38bdf8',
                fillOpacity: 1
            }
        )
        .bindPopup(title)
        .addTo(scannedMarkers);
    }

    // =====================================================
    // MAP CLICK / REVERSE GEOCODING
    // =====================================================

    map.on('click', async function (event) {

        const lat = event.latlng.lat;

        const lng = event.latlng.lng;

        scannedMarkers.clearLayers();

        const marker = addScanMarker(
            lat,
            lng,
            'Checking location...'
        );

        try {

            const response = await fetch(
                `/api/maps/reverse-geocode?lat=${encodeURIComponent(lat)}&lng=${encodeURIComponent(lng)}`,
                {
                    credentials: 'same-origin'
                }
            );

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }

            const geo = await response.json();

            const popup = document.createElement('div');

            const title = document.createElement('strong');

            const coordinates = document.createElement('div');

            title.textContent =
                geo.formattedAddress || 'Unknown location';

            coordinates.textContent =
                `Lat: ${lat.toFixed(5)} | Lng: ${lng.toFixed(5)}`;

            popup.append(
                title,
                document.createElement('br'),
                coordinates
            );

            marker.bindPopup(popup).openPopup();

        } catch (error) {

            console.error('Reverse geocoding failed:', error);

            marker.bindPopup(
                `Scanned location<br>
                 Lat: ${lat.toFixed(5)}<br>
                 Lng: ${lng.toFixed(5)}`
            ).openPopup();

        }
    });

    // =====================================================
    // LOCATION SEARCH
    // =====================================================

    const SearchControl = L.Control.extend({

        options: {
            position: 'topleft'
        },

        onAdd: function () {

            const container = L.DomUtil.create(
                'div',
                'leaflet-bar tw-map-search'
            );

            container.style.cssText = `
                background:white;
                padding:9px;
                border-radius:9px;
                width:235px;
            `;

            container.innerHTML = `
                <input
                    id="tw-location-search"
                    type="text"
                    placeholder="Search a location..."
                    aria-label="Search a location"
                    style="
                        width:100%;
                        padding:8px;
                        border:1px solid #d1d5db;
                        border-radius:6px;
                    "
                >

                <button
                    id="tw-search-button"
                    type="button"
                    style="
                        margin-top:7px;
                        width:100%;
                        padding:8px;
                        border:0;
                        border-radius:6px;
                        background:#172554;
                        color:white;
                        cursor:pointer;
                    "
                >
                    Search Location
                </button>
            `;

            L.DomEvent.disableClickPropagation(container);

            L.DomEvent.disableScrollPropagation(container);

            return container;
        }
    });

    map.addControl(new SearchControl());

    const searchButton = document.getElementById(
        'tw-search-button'
    );

    const searchInput = document.getElementById(
        'tw-location-search'
    );

    // =====================================================
    // SEARCH FUNCTION
    // =====================================================

    async function searchLocation() {

        const query = searchInput.value.trim();

        if (!query) {
            alert('Please enter a location.');
            return;
        }

        searchButton.disabled = true;

        searchButton.textContent = 'Searching...';

        try {

            const url =
                'https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=' +
                encodeURIComponent(query);

            const response = await fetch(url);

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }

            const results = await response.json();

            if (!results.length) {
                alert('Location not found.');
                return;
            }

            const result = results[0];

            const lat = Number(result.lat);

            const lng = Number(result.lon);

            if (
                !Number.isFinite(lat) ||
                !Number.isFinite(lng)
            ) {
                throw new Error('Invalid location coordinates.');
            }

            map.flyTo(
                [lat, lng],
                15
            );

            scannedMarkers.clearLayers();

            addScanMarker(
                lat,
                lng,
                escapeHtml(result.display_name)
            ).openPopup();

        } catch (error) {

            console.error('Location search failed:', error);

            alert('Location search failed. Please try again.');

        } finally {

            searchButton.disabled = false;

            searchButton.textContent = 'Search Location';

        }
    }

    searchButton.addEventListener(
        'click',
        searchLocation
    );

    searchInput.addEventListener(
        'keydown',
        event => {

            if (event.key === 'Enter') {
                searchLocation();
            }

        }
    );

    // =====================================================
    // FULLSCREEN CONTROL
    // =====================================================

    const FullscreenControl = L.Control.extend({

        options: {
            position: 'bottomleft'
        },

        onAdd: function () {

            const button = L.DomUtil.create(
                'button',
                'tw-map-fullscreen'
            );

            button.type = 'button';

            button.textContent = '⛶ Fullscreen';

            button.style.cssText = `
                background:#111c2e;
                color:white;
                padding:9px 13px;
                border:1px solid #40516a;
                border-radius:7px;
                cursor:pointer;
            `;

            L.DomEvent.disableClickPropagation(button);

            L.DomEvent.on(
                button,
                'click',
                function () {

                    if (!document.fullscreenElement) {

                        mapDiv.requestFullscreen?.();

                    } else {

                        document.exitFullscreen?.();

                    }

                }
            );

            return button;
        }
    });

    map.addControl(new FullscreenControl());

    document.addEventListener(
        'fullscreenchange',
        () => {

            setTimeout(
                () => map.invalidateSize(),
                200
            );

        }
    );

    // =====================================================
    // LIVE COORDINATES CONTROL
    // =====================================================

    const CoordinateControl = L.Control.extend({

        options: {
            position: 'bottomleft'
        },

        onAdd: function () {

            const container = L.DomUtil.create(
                'div',
                'tw-map-coordinates'
            );

            container.style.cssText = `
                padding:8px 11px;
                border-radius:6px;
                font-size:12px;
                background:white;
                color:#111827;
            `;

            container.textContent =
                `Lat: ${WARANGAL[0].toFixed(5)} | Lng: ${WARANGAL[1].toFixed(5)}`;

            return container;
        }
    });

    const coordinateControl = new CoordinateControl();

    map.addControl(coordinateControl);

    map.on('mousemove', event => {

        coordinateControl.getContainer().textContent =
            `Lat: ${event.latlng.lat.toFixed(5)} | Lng: ${event.latlng.lng.toFixed(5)}`;

    });

    // =====================================================
    // MAP RESIZE
    // =====================================================

    requestAnimationFrame(() => {

        map.invalidateSize();

    });

    console.info(
        'TerraWatch village monitoring map initialized successfully.'
    );

})();
