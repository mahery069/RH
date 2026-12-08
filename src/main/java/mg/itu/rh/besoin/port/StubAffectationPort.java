package mg.itu.rh.besoin.port;

import org.springframework.stereotype.Service;

/** STUB TEMPORAIRE : a supprimer quand le module 4 fournit AffectationPort. */
@Service
public class StubAffectationPort implements AffectationPort {

    @Override
    public long compterAffectationsActives(Long idPoste) {
        return 0;
    }

    @Override
    public boolean affectationActiveSurPoste(Long idAffectation, Long idPoste) {
        return true;
    }
}
