/* Gestion RH — comportements communs à toutes les pages (aucune dépendance).
   Animations : voir la section 28 de rh.css. Toute animation JS respecte prefers-reduced-motion. */
(function () {
  'use strict';

  // 1. Met en évidence le lien de navigation de la page courante.
  //    Le lien dont le chemin est le plus long préfixe de l'URL gagne
  //    (/admin/utilisateurs/3 active « Utilisateurs », pas « Admin »).
  var chemin = window.location.pathname.replace(/\/$/, '');
  var meilleur = null;
  var longueur = -1;
  var filPage = document.querySelector('[data-fil-ariane-page]');
  if (filPage && document.title) {
    filPage.textContent = document.title.replace(/\s+[–-]\s+Gestion RH$/, '');
  }
  document.querySelectorAll('.rh-nav__lien[href]').forEach(function (lien) {
    var cible = new URL(lien.href, window.location.href).pathname.replace(/\/$/, '');
    var correspond = chemin === cible || chemin.indexOf(cible + '/') === 0;
    if (correspond && cible.length > longueur) {
      meilleur = lien;
      longueur = cible.length;
    }
  });
  if (meilleur) {
    meilleur.setAttribute('aria-current', 'page');
  }

  // 2. Cible du lien « Aller au contenu » pour les pages pas encore migrées
  //    (elles n'ont pas de <main id="contenu">).
  if (!document.getElementById('contenu')) {
    var zone = document.querySelector('body > .container, body > .rh-page');
    if (zone) {
      zone.id = 'contenu';
      zone.setAttribute('role', 'main');
    }
  }
  var contenu = document.getElementById('contenu');
  if (contenu && !contenu.hasAttribute('tabindex')) {
    contenu.setAttribute('tabindex', '-1');
  }

  // 2 bis. Après un envoi refusé, place le focus sur le résumé des erreurs.
  var resume = document.querySelector('[data-erreurs]');
  if (resume) { resume.focus(); }

  // 3. Confirmation avant une action destructive :
  //    <button data-confirmer="Rejeter définitivement cette demande ?">
  document.addEventListener('click', function (e) {
    var bouton = e.target.closest('[data-confirmer]');
    if (bouton && !window.confirm(bouton.getAttribute('data-confirmer'))) {
      e.preventDefault();
    }
  });
  // 4. Compteurs animés sur les indicateurs : <span data-compteur>12</span>
  //    La valeur réelle est déjà dans le HTML (lisible sans JS et par les lecteurs d'écran) ;
  //    on ne fait que l'animer de 0 à cette valeur, une seule fois.
  var reduit = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (!reduit && 'requestAnimationFrame' in window) {
    var duree = parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--rh-ms-1200')) || 1200;
    document.querySelectorAll('[data-compteur]').forEach(function (el) {
      var cible = parseInt(el.textContent.replace(/\s/g, ''), 10);
      if (isNaN(cible) || cible <= 0) { return; }
      el.setAttribute('aria-label', String(cible));
      var debut = null;
      function pas(t) {
        if (debut === null) { debut = t; }
        var p = Math.min((t - debut) / duree, 1);
        var adouci = 1 - Math.pow(1 - p, 3); // décélération
        el.textContent = String(Math.round(cible * adouci));
        if (p < 1) { window.requestAnimationFrame(pas); }
      }
      el.textContent = '0';
      window.requestAnimationFrame(pas);
    });
  }
})();
