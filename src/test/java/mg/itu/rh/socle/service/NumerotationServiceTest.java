package mg.itu.rh.socle.service;

import mg.itu.rh.socle.model.CompteurNumerotation;
import mg.itu.rh.socle.repository.CompteurNumerotationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NumerotationServiceTest {

    @Mock
    private CompteurNumerotationRepository repository;

    @InjectMocks
    private NumerotationService service;

    @Test
    void testGenererNumero_NouveauCompteur() {
        when(repository.findByPrefixeAndAnnee("DA", 2026)).thenReturn(Optional.empty());
        when(repository.save(any(CompteurNumerotation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String numero = service.genererNumero("DA", 2026);

        assertNotNull(numero);
        assertTrue(numero.startsWith("DA-2026-"));
        assertEquals("DA-2026-0001", numero);
        verify(repository, times(1)).save(any(CompteurNumerotation.class));
    }

    @Test
    void testGenererNumero_CompteurExistant() {
        CompteurNumerotation compteur = new CompteurNumerotation();
        compteur.setPrefixe("DA");
        compteur.setAnnee(2026);
        compteur.setDernierNumero(5);

        when(repository.findByPrefixeAndAnnee("DA", 2026)).thenReturn(Optional.of(compteur));
        when(repository.save(any(CompteurNumerotation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String numero = service.genererNumero("DA", 2026);

        assertNotNull(numero);
        assertEquals("DA-2026-0006", numero);
        verify(repository, times(1)).save(any(CompteurNumerotation.class));
    }

    @Test
    void testGenererNumero_AnneeCourante() {
        when(repository.findByPrefixeAndAnnee(eq("BC"), any())).thenReturn(Optional.empty());
        when(repository.save(any(CompteurNumerotation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String numero = service.genererNumero("BC");

        assertNotNull(numero);
        assertTrue(numero.startsWith("BC-"));
    }

    @Test
    void testGetDernierNumero() {
        when(repository.findDernierNumero("DA", 2026)).thenReturn(10);

        Integer dernier = service.getDernierNumero("DA", 2026);

        assertEquals(10, dernier);
    }
}
