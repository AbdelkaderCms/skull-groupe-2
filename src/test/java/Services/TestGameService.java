package Services;

import Entities.*;
import Exceptions.ConflictException;
import Exceptions.ForbiddenException;
import Exceptions.InvalidPayloadException;
import Exceptions.NotFoundException;
import Exceptions.UnauthorizedException;
import Models.EtatMancheData;
import Models.RevelationData;
import Repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TestGameService {
    @Mock
    private JoueurRepository joueurRepository;
    @Mock
    private PartieRepository partieRepository;
    @Mock
    private MembreRepository membreRepository;
    @Mock
    private MancheRepository mancheRepository;
    @Mock
    private EnchereRepository enchereRepository;
    @Mock
    private EvenementRepository evenementRepository;
    @Mock
    private SetRepository setRepository;
    @Mock
    private RevelationRepository revelationRepository;
    @InjectMocks
    private GameService gameService;

    private MembreEntity jean;
    private MembreEntity bob;
    private MembreEntity lea;
    private int idCoup;

    @BeforeEach
    public void initialisation() {
        jean = membre(1L, "jean");
        bob = membre(2L, "bob");
        lea = membre(3L, "lea");
        idCoup = 100;
    }

    private MembreEntity membre(Long id, String pseudo) {
        MembreEntity membre = new MembreEntity();
        membre.setId(id);
        membre.setPseudo(pseudo);
        return membre;
    }

    private PartieEntity partie(Long id, int nbJoueurs, JoueurEntity... joueurs) {
        PartieEntity partie = new PartieEntity(nbJoueurs, 0);
        ReflectionTestUtils.setField(partie, "id", id);
        ReflectionTestUtils.setField(partie, "joueurs", new HashSet<>(List.of(joueurs)));
        ReflectionTestUtils.setField(partie, "mancheEntities", new HashSet<MancheEntity>());
        return partie;
    }

    private MancheEntity manche(Integer id, PartieEntity partie) {
        MancheEntity manche = new MancheEntity();
        manche.setId(id);
        manche.setEstEnCours(true);
        ReflectionTestUtils.setField(manche, "coupEntities", new HashSet<CoupEntity>());
        partie.getMancheEntities().add(manche);
        return manche;
    }

    private TuileEntity tuile(Integer id, TypeTuile type) {
        TuileEntity tuile = new TuileEntity();
        tuile.setId(id);
        tuile.setType(type);
        return tuile;
    }

    private SetEntity set(Integer id, TuileEntity... tuiles) {
        SetEntity set = new SetEntity();
        ReflectionTestUtils.setField(set, "id", id);
        ReflectionTestUtils.setField(set, "tuileEntities", new HashSet<>(List.of(tuiles)));
        return set;
    }

    private PoseTuileEntity pose(MancheEntity manche, MembreEntity membre, TuileEntity tuile) {
        PoseTuileEntity pose = new PoseTuileEntity();
        pose.setId(idCoup++);
        pose.setMembreEntity(membre);
        pose.setTuileEntity(tuile);
        manche.getCoupEntities().add(pose);
        return pose;
    }

    private void passe(MancheEntity manche, MembreEntity membre) {
        PasseEntity passe = new PasseEntity();
        passe.setId(idCoup++);
        passe.setMembreEntity(membre);
        manche.getCoupEntities().add(passe);
    }

    private void revele(MancheEntity manche, MembreEntity challenger, PoseTuileEntity pose) {
        RevelationEntity revelation = new RevelationEntity(challenger, pose.getTuileEntity(), pose.getMembreEntity());
        revelation.setId(idCoup++);
        manche.getCoupEntities().add(revelation);
    }

    private EnchereEntity enchere(MancheEntity manche, MembreEntity membre, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(idCoup++);
        enchere.setMembreEntity(membre);
        manche.getCoupEntities().add(enchere);
        return enchere;
    }

    private EnchereEntity nouvelleEnchere(Long joueurId, Integer valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        MembreEntity membre = new MembreEntity();
        membre.setId(joueurId);
        enchere.setMembreEntity(membre);
        return enchere;
    }

    private void connecte(MembreEntity membre) {
        when(membreRepository.existsByPseudo(membre.getPseudo())).thenReturn(true);
        when(membreRepository.findByPseudo(membre.getPseudo())).thenReturn(membre);
    }

    private void existe(PartieEntity partie) {
        when(partieRepository.findById(partie.getId())).thenReturn(Optional.of(partie));
    }

    private MancheEntity mancheAvecTroisTuilesPosees(PartieEntity partie) {
        MancheEntity manche = manche(5, partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        pose(manche, lea, tuile(30, TypeTuile.FLEUR));
        manche.setJoueurCourant(jean);
        return manche;
    }

    @Test
    public void testRejoindrePartieOK() {
        PartieEntity partie = partie(1L, 3, jean);
        SetEntity setCourant = set(2);
        bob.setSetCourant(setCourant);
        connecte(bob);
        existe(partie);

        gameService.rejoindrePartie(1L, "bob");

        assertTrue(partie.getJoueurs().contains(bob));
        assertEquals(setCourant, bob.getSetEntity());
        verify(partieRepository).save(partie);
    }

    @Test
    public void testRejoindrePartieDernierePlaceLibre() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        lea.setSetCourant(set(2));
        connecte(lea);
        existe(partie);

        gameService.rejoindrePartie(1L, "lea");

        assertEquals(3, partie.getJoueurs().size());
    }

    @Test
    public void testRejoindrePartieSansSetCourantSetAuHasard() {
        PartieEntity partie = partie(1L, 3, jean);
        SetEntity seulSet = set(7);
        connecte(bob);
        existe(partie);
        when(setRepository.findAll()).thenReturn(List.of(seulSet));

        gameService.rejoindrePartie(1L, "bob");

        assertEquals(seulSet, bob.getSetEntity());
    }

    @Test
    public void testRejoindrePartieDejaDansLaPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(bob);
        existe(partie);

        gameService.rejoindrePartie(1L, "bob");

        assertEquals(2, partie.getJoueurs().size());
        verify(partieRepository, never()).save(any(PartieEntity.class));
    }

    @Test
    public void testRejoindrePartieComplete() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MembreEntity zoe = membre(4L, "zoe");
        connecte(zoe);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.rejoindrePartie(1L, "zoe"));
        assertEquals("Partie complète", exception.getMessage());
    }

    @Test
    public void testRejoindrePartieEnCours() {
        PartieEntity partie = partie(1L, 3, jean);
        manche(5, partie);
        connecte(bob);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.rejoindrePartie(1L, "bob"));
        assertEquals("Partie en cours", exception.getMessage());
    }

    @Test
    public void testRejoindrePartieInexistante() {
        connecte(bob);
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.rejoindrePartie(9L, "bob"));
    }

    @Test
    public void testRejoindrePartieJoueurInconnu() {
        when(membreRepository.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> gameService.rejoindrePartie(1L, "inconnu"));
    }

    @Test
    public void testConsulterEnchereCouranteSansEnchere() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        assertNull(gameService.consulterEnchereCourante(1L, 5));
    }

    @Test
    public void testConsulterEnchereCouranteRenvoieLaDerniere() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, jean, 1);
        EnchereEntity derniere = enchere(manche, bob, 2);
        existe(partie);

        assertSame(derniere, gameService.consulterEnchereCourante(1L, 5));
    }

    @Test
    public void testConsulterEnchereCouranteMancheIntrouvable() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.consulterEnchereCourante(1L, 99));
        assertEquals("Manche introuvable", exception.getMessage());
    }

    @Test
    public void testEncherirOK() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        connecte(jean);
        existe(partie);
        EnchereEntity enchere = nouvelleEnchere(1L, 1);

        EtatMancheData etat = gameService.encherir(1L, 5, "jean", enchere);

        assertSame(jean, etat.getEnchere().getMembreEntity());
        assertEquals(bob, manche.getJoueurCourant());
        assertNull(manche.getJoueurEntity());
        assertTrue(manche.getCoupEntities().contains(enchere));
        verify(enchereRepository).save(enchere);
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testEncherirEgaleAuNombreDeTuilesDesigneLeChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        connecte(jean);
        existe(partie);

        gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 3));

        assertEquals(jean, manche.getJoueurEntity());
        assertEquals(jean, manche.getJoueurCourant());
    }

    @Test
    public void testEncherirAuDessusDuNombreDeTuiles() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecte(jean);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 4)));
        assertEquals("Enchère impossible", exception.getMessage());
    }

    @Test
    public void testEncherirEgaleAEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 2);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 2)));
    }

    @Test
    public void testEncherirJusteAuDessusDeEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 1);
        connecte(jean);
        existe(partie);

        EtatMancheData etat = gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 2));

        assertEquals(2, etat.getEnchere().getValeur());
    }

    @Test
    public void testEncherirJoueurSuivantSauteCeuxQuiOntPasse() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, bob);
        connecte(jean);
        existe(partie);

        gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 1));

        assertEquals(lea, manche.getJoueurCourant());
    }

    @Test
    public void testEncherirPasSonTour() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecte(bob);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "bob", nouvelleEnchere(2L, 1)));
        verify(enchereRepository, never()).save(any(EnchereEntity.class));
    }

    @Test
    public void testEncherirPourUnAutreJoueur() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(2L, 1)));
    }

    @Test
    public void testEncherirJoueurRetire() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, jean);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirJoueurHorsPartie() {
        PartieEntity partie = partie(1L, 3, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        manche.setJoueurCourant(jean);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirEncheresTerminees() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        manche.setJoueurEntity(bob);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirValeurManquante() {
        assertThrows(InvalidPayloadException.class, () -> gameService.encherir(1L, 5, "jean", nouvelleEnchere(1L, null)));
    }

    @Test
    public void testEncherirMancheIntrouvable() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        connecte(jean);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.encherir(1L, 99, "jean", nouvelleEnchere(1L, 1)));
        assertEquals("Partie ou manche introuvable", exception.getMessage());
    }

    @Test
    public void testEncherirJoueurInconnu() {
        when(membreRepository.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> gameService.encherir(1L, 5, "inconnu", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testRevelerTuileCommenceParLaPileDuChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        PoseTuileEntity poseJean = pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        enchere(manche, jean, 2);
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, 5, "jean", 1L);

        assertSame(poseJean.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertEquals(jean, revelation.getRevelation().getJoueurEntity());
        assertEquals(jean, revelation.getRevelation().getMembreEntity());
        assertTrue(manche.getCoupEntities().contains(revelation.getRevelation()));
        verify(revelationRepository).save(revelation.getRevelation());
        assertEquals("EN_COURS", revelation.getStatut());
        assertEquals(1, revelation.getFleursRevelees());
        assertEquals(2, revelation.getObjectif());
    }

    @Test
    public void testRevelerTuilePasseAuxAutresApresSaPile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        PoseTuileEntity poseJean = pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        revele(manche, jean, poseJean);
        PoseTuileEntity poseBob = pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        enchere(manche, jean, 3);
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, 5, "jean", 1L);

        assertSame(poseBob.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertEquals(bob, revelation.getRevelation().getJoueurEntity());
        assertEquals(2, revelation.getFleursRevelees());
    }

    @Test
    public void testRevelerTuileDefiReussi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        enchere(manche, jean, 1);
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, 5, "jean", 1L);

        assertEquals("REUSSI", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertTrue(manche.getEstGagnee());
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testRevelerTuileCraneDefiEchoue() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        TuileEntity tuilePerdue = tuile(11, TypeTuile.FLEUR);
        jean.setSetEntity(set(1, tuilePerdue));
        MancheEntity manche = manche(5, partie);
        pose(manche, bob, tuile(30, TypeTuile.CRANE));
        enchere(manche, jean, 2);
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, 5, "jean", 1L);

        assertEquals("ECHOUE", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertFalse(manche.getEstGagnee());
        assertEquals(tuilePerdue, manche.getTuileEntity());
    }

    @Test
    public void testRevelerTuilePlusDeTuile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        enchere(manche, jean, 1);
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, 5, "jean", 1L));
        assertEquals("Le joueur n'a plus de tuile à révéler", exception.getMessage());
    }

    @Test
    public void testRevelerTuilePasChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        manche.setJoueurEntity(jean);
        connecte(bob);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, 5, "bob", 2L));
        assertEquals("Révélation impossible", exception.getMessage());
    }

    @Test
    public void testRevelerTuileSansDefi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.revelerTuile(1L, 5, "jean", 1L));
    }

    @Test
    public void testRevelerTuileJoueurIdDifferent() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(5, partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        manche.setJoueurEntity(jean);
        connecte(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.revelerTuile(1L, 5, "jean", 2L));
    }

    @Test
    public void testRevelerTuileMancheIntrouvable() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        connecte(jean);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.revelerTuile(1L, 99, "jean", 1L));
        assertEquals("Partie ou manche introuvable", exception.getMessage());
    }

    @Test
    public void testQuitterPartieEnCoursEnregistreEvenement() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        EnchereEntity dernierCoup = enchere(manche, bob, 1);
        connecte(lea);
        existe(partie);

        gameService.quitterPartie(1L, 3L, "lea");

        ArgumentCaptor<EvenementEntity> evenement = ArgumentCaptor.forClass(EvenementEntity.class);
        verify(evenementRepository).save(evenement.capture());
        assertEquals(lea, evenement.getValue().getMembreEntity());
        assertEquals(dernierCoup, evenement.getValue().getCoupsEntity());
        assertTrue(partie.getJoueurs().contains(lea));
    }

    @Test
    public void testQuitterPartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(bob);
        existe(partie);

        gameService.quitterPartie(1L, 2L, "bob");

        assertFalse(partie.getJoueurs().contains(bob));
        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartieTerminee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        mancheAvecTroisTuilesPosees(partie);
        ReflectionTestUtils.setField(partie, "gagnantEntity", jean);
        connecte(bob);
        existe(partie);

        gameService.quitterPartie(1L, 2L, "bob");

        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartiePourUnAutreJoueur() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(jean);
        existe(partie);

        ForbiddenException exception = assertThrows(ForbiddenException.class,
                () -> gameService.quitterPartie(1L, 2L, "jean"));
        assertEquals("Accès Interdit", exception.getMessage());
    }

    @Test
    public void testQuitterPartieJoueurAbsent() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(lea);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.quitterPartie(1L, 3L, "lea"));
        assertEquals("Joueur inexistant", exception.getMessage());
    }

    @Test
    public void testQuitterPartieInexistante() {
        connecte(jean);
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.quitterPartie(9L, 1L, "jean"));
    }

    @Test
    public void testQuitterPartieJoueurInconnu() {
        when(membreRepository.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> gameService.quitterPartie(1L, 1L, "inconnu"));
    }
}
