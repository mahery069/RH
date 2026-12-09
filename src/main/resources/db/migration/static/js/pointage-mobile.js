'use strict';

(() => {
    const bouton = document.querySelector('[data-mode][data-api]');
    if (!bouton) return;

    const resultat = document.getElementById('resultat');
    const csrf = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const scanner = document.getElementById('scanner-pointage-qr');
    if (scanner && window.RhMobile?.isNativeApp()) {
        scanner.hidden = false;
        scanner.addEventListener('click', async () => {
            scanner.disabled = true;
            resultat.textContent = 'Ouverture du scanner QR…';
            try {
                const valeur = await window.RhMobile.scanPointageQr();
                if (!valeur) {
                    resultat.textContent = 'Aucun QR code détecté.';
                    return;
                }
                const url = new URL(valeur);
                if (url.origin !== window.location.origin || url.pathname !== '/temps/scan'
                    || !url.searchParams.get('j')) {
                    throw new Error('Ce QR code ne correspond pas à un pointage de cette application.');
                }
                window.location.assign(url.href);
            } catch (error) {
                console.error('Échec du scan QR :', error);
                resultat.textContent = error.message || 'Impossible de scanner le QR code.';
            } finally {
                scanner.disabled = false;
            }
        });
    }
    bouton.addEventListener('click', () => {
        if (!window.RhMobile?.isNativeApp() && !navigator.geolocation) {
            resultat.textContent = 'La géolocalisation n’est pas disponible sur cet appareil.';
            return;
        }
        bouton.disabled = true;
        resultat.textContent = 'Vérification de la position…';
        const transmettrePosition = async position => {
            try {
                let appareil = localStorage.getItem('rh-device-id');
                if (!appareil) {
                    appareil = 'device-' + Date.now() + '-' + Math.random().toString(36).substr(2, 9);
                    localStorage.setItem('rh-device-id', appareil);
                }
                const plateforme = /android/i.test(navigator.userAgent) ? 'ANDROID'
                    : /iphone|ipad|ipod/i.test(navigator.userAgent) ? 'IOS' : 'NAVIGATEUR';
                const headers = {'Content-Type': 'application/json'};
                if (csrf && csrfHeader) headers[csrfHeader] = csrf;
                const payload = {
                    mode: bouton.dataset.mode,
                    latitude: position.coords.latitude,
                    longitude: position.coords.longitude,
                    precision: position.coords.accuracy,
                    identifiantAppareil: appareil,
                    nomAppareil: navigator.userAgent.slice(0, 100),
                    plateforme
                };
                const jeton = document.getElementById('jeton')?.value;
                if (jeton) payload.jeton = jeton;
                const response = await fetch(bouton.dataset.api, {
                    method: 'POST',
                    headers,
                    body: JSON.stringify(payload)
                });
                const body = await response.json();
                resultat.textContent = body.message || (response.ok
                    ? 'Pointage enregistré.'
                    : 'Le pointage a été refusé.');
                if (!response.ok) bouton.disabled = false;
            } catch (error) {
                console.error('Échec de l’envoi du pointage :', error);
                resultat.textContent = 'Erreur lors de l’envoi du pointage (' + error.message + '). Réessayez.';
                bouton.disabled = false;
            }
        };
        const echecPosition = error => {
            console.error('Géolocalisation indisponible :', error);
            resultat.textContent = 'Position indisponible. Autorisez la géolocalisation puis réessayez ; aucun pointage n’a été envoyé.';
            bouton.disabled = false;
        };
        if (window.RhMobile?.isNativeApp()) {
            window.RhMobile.getCurrentPosition().then(transmettrePosition).catch(echecPosition);
        } else {
            navigator.geolocation.getCurrentPosition(transmettrePosition, echecPosition,
                {enableHighAccuracy: true, timeout: 10000, maximumAge: 0});
        }
    });
})();
