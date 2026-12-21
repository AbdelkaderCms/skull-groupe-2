package skull.Services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import skull.Entities.*;
import skull.Exceptions.*;
import skull.Models.EtatMancheData;
import skull.Models.RevelationData;
import skull.Repositories.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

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
    @Mock
    private TuileRepository tuileRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PoseTuileRepository poseTuileRepository;
    @Mock
    private PasseRepository passeRepository;
    @Mock
    private IAService iaService;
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
        membre.setSetEntity(set(id.intValue(), tuile(id.intValue() * 10, TypeTuile.FLEUR)));
        return membre;
    }

    private PartieEntity partie(Long id, int nbJoueurs, JoueurEntity... joueurs) {
        PartieEntity partie = new PartieEntity(nbJoueurs, 0);
        ReflectionTestUtils.setField(partie, "id", id);
        ReflectionTestUtils.setField(partie, "joueurs", new ArrayList<>(List.of(joueurs)));
        ReflectionTestUtils.setField(partie, "mancheEntities", new ArrayList<MancheEntity>());
        return partie;
    }

    private MancheEntity manche(PartieEntity partie) {
        MancheEntity manche = new MancheEntity();
        manche.setId(5);
        ReflectionTestUtils.setField(manche, "coupEntities", new ArrayList<CoupEntity>());
        partie.ajoutManche(manche);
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

    private PoseTuileEntity pose(MancheEntity manche, JoueurEntity joueur, TuileEntity tuile) {
        PoseTuileEntity pose = new PoseTuileEntity(joueur, tuile);
        pose.setId(idCoup++);
        manche.getCoupEntities().add(pose);
        return pose;
    }

    private void passe(MancheEntity manche, JoueurEntity joueur) {
        PasseEntity passe = new PasseEntity(joueur);
        passe.setId(idCoup++);
        manche.getCoupEntities().add(passe);
    }

    private EnchereEntity enchere(MancheEntity manche, JoueurEntity joueur, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(idCoup++);
        enchere.setJoueurEntity(joueur);
        manche.getCoupEntities().add(enchere);
        return enchere;
    }

    private void revele(MancheEntity manche, JoueurEntity challenger, PoseTuileEntity pose) {
        RevelationEntity revelation = new RevelationEntity(challenger, pose.getTuileEntity(), pose.getJoueurEntity());
        revelation.setId(idCoup++);
        manche.getCoupEntities().add(revelation);
    }

    private EnchereEntity nouvelleEnchere(Long joueurId, Integer valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        MembreEntity membre = new MembreEntity();
        membre.setId(joueurId);
        enchere.setJoueurEntity(membre);
        return enchere;
    }

    private void connecte(MembreEntity membre) {
        when(membreRepository.existsByPseudo(membre.getPseudo())).thenReturn(true);
        when(membreRepository.findByPseudo(membre.getPseudo())).thenReturn(Optional.of(membre));
    }

    private void connecteJoueur(MembreEntity membre) {
        when(joueurRepository.existsByPseudo(membre.getPseudo())).thenReturn(true);
        when(joueurRepository.findByPseudo(membre.getPseudo())).thenReturn(Optional.of(membre));
    }

    private void sauvegardeManches() {
        when(mancheRepository.save(any(MancheEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void existe(PartieEntity partie) {
        when(partieRepository.findById(partie.getId())).thenReturn(Optional.of(partie));
    }

    private MancheEntity mancheAvecTroisTuilesPosees(PartieEntity partie) {
        MancheEntity manche = manche(partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        pose(manche, lea, tuile(30, TypeTuile.FLEUR));
        partie.setJoueurCourant(jean);
        return manche;
    }

    private MancheEntity mancheEnResolution(PartieEntity partie) {
        MancheEntity manche = manche(partie);
        partie.setJoueurCourant(jean);
        manche.setJoueurEntity(jean);
        return manche;
    }

    @Test
    public void testRejoindrePartieOK() {
        PartieEntity partie = partie(1L, 3, jean);
        SetEntity setCourant = set(9);
        bob.setSetEntity(setCourant);
        connecte(bob);
        existe(partie);

        gameService.rejoindrePartie(1L, "bob");

        assertTrue(partie.getJoueurs().contains(bob));
        assertEquals(setCourant, bob.getSetEntity());
        assertTrue(partie.getMancheEntities().isEmpty());
        verify(partieRepository).save(partie);
    }

    @Test
    public void testRejoindrePartieDernierePlaceLanceLaPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(lea);
        existe(partie);
        sauvegardeManches();

        gameService.rejoindrePartie(1L, "lea");

        assertEquals(3, partie.getJoueurs().size());
        assertEquals(jean, partie.getJoueurCourant());
        assertEquals(1, partie.getMancheEntities().size());
    }

    @Test
    public void testRejoindrePartieSansSetCourantSetAuHasard() {
        PartieEntity partie = partie(1L, 3, jean);
        SetEntity seulSet = set(7);
        bob.setSetEntity(null);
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
        manche(partie);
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

        assertNull(gameService.consulterEnchereCourante(1L));
    }

    @Test
    public void testConsulterEnchereCouranteRenvoieLaDerniere() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, jean, 1);
        EnchereEntity derniere = enchere(manche, bob, 2);
        existe(partie);

        assertSame(derniere, gameService.consulterEnchereCourante(1L));
    }

    @Test
    public void testConsulterEnchereCourantePartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.consulterEnchereCourante(1L));
        assertEquals("Manche introuvable", exception.getMessage());
    }

    @Test
    public void testConsulterEnchereCourantePartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.consulterEnchereCourante(9L));
    }

    @Test
    public void testEncherirOK() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(jean);
        existe(partie);
        EnchereEntity enchere = nouvelleEnchere(1L, 1);

        EtatMancheData etat = gameService.encherir(1L, "jean", enchere);

        assertSame(jean, etat.getEnchere().getJoueurEntity());
        assertEquals(bob, partie.getJoueurCourant());
        assertNull(manche.getJoueurEntity());
        assertTrue(manche.getCoupEntities().contains(enchere));
        verify(enchereRepository).save(enchere);
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testEncherirEgaleAuNombreDeTuilesDesigneLeChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(jean);
        existe(partie);

        gameService.encherir(1L, "jean", nouvelleEnchere(1L, 3));

        assertEquals(jean, manche.getJoueurEntity());
        assertEquals(jean, partie.getJoueurCourant());
    }

    @Test
    public void testEncherirAuDessusDuNombreDeTuiles() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(jean);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 4)));
        assertEquals("Enchère impossible", exception.getMessage());
    }

    @Test
    public void testEncherirEgaleAEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 2);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 2)));
    }

    @Test
    public void testEncherirJusteAuDessusDeEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 1);
        connecteJoueur(jean);
        existe(partie);

        EtatMancheData etat = gameService.encherir(1L, "jean", nouvelleEnchere(1L, 2));

        assertEquals(2, etat.getEnchere().getValeur());
    }

    @Test
    public void testEncherirJoueurSuivantSauteCeuxQuiOntPasse() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, bob);
        connecteJoueur(jean);
        existe(partie);

        gameService.encherir(1L, "jean", nouvelleEnchere(1L, 1));

        assertEquals(lea, partie.getJoueurCourant());
    }

    @Test
    public void testEncherirPasSonTour() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(bob);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "bob", nouvelleEnchere(2L, 1)));
        verify(enchereRepository, never()).save(any(EnchereEntity.class));
    }

    @Test
    public void testEncherirPourUnAutreJoueur() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(2L, 1)));
    }

    @Test
    public void testEncherirJoueurQuiAPasse() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, jean);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirJoueurHorsPartie() {
        PartieEntity partie = partie(1L, 3, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirEncheresTerminees() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        manche.setJoueurEntity(bob);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirValeurManquante() {
        assertThrows(InvalidPayloadException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, null)));
    }

    @Test
    public void testEncherirPartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        connecteJoueur(jean);
        existe(partie);

        assertThrows(NotFoundException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testEncherirJoueurInconnu() {
        when(joueurRepository.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> gameService.encherir(1L, "inconnu", nouvelleEnchere(1L, 1)));
    }

    @Test
    public void testRevelerTuileCommenceParLaPileDuChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        PoseTuileEntity poseJean = pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        enchere(manche, jean, 2);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertSame(poseJean.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertEquals(jean, revelation.getRevelation().getJoueurEntity());
        assertEquals(jean, revelation.getRevelation().getJoueurEntityReveler());
        assertEquals("EN_COURS", revelation.getStatut());
        assertEquals(1, revelation.getFleursRevelees());
        assertEquals(2, revelation.getObjectif());
        assertTrue(manche.getCoupEntities().contains(revelation.getRevelation()));
        verify(revelationRepository).save(revelation.getRevelation());
    }

    @Test
    public void testRevelerTuileRetourneLaTuileDuDessus() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        PoseTuileEntity dessus = pose(manche, jean, tuile(11, TypeTuile.FLEUR));
        enchere(manche, jean, 3);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertSame(dessus.getTuileEntity(), revelation.getRevelation().getTuileEntity());
    }

    @Test
    public void testRevelerTuileChezUnAutreAvantDAvoirViderSaPile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        enchere(manche, jean, 2);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, "jean", "bob"));
        assertEquals("Le challenger doit révéler toutes ces tuiles en premier", exception.getMessage());
    }

    @Test
    public void testRevelerTuileChezUnAutreApresSaPile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        PoseTuileEntity poseJean = pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        PoseTuileEntity poseBob = pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        enchere(manche, jean, 3);
        revele(manche, jean, poseJean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "bob");

        assertSame(poseBob.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertEquals(bob, revelation.getRevelation().getJoueurEntityReveler());
        assertEquals(2, revelation.getFleursRevelees());
        assertEquals("EN_COURS", revelation.getStatut());
    }

    @Test
    public void testRevelerTuileDefiReussi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        enchere(manche, jean, 1);
        existe(partie);
        sauvegardeManches();

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertEquals("REUSSI", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertTrue(manche.getEstGagnee());
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testRevelerTuileCraneDefiEchoue() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        SetEntity setJean = set(1, tuile(11, TypeTuile.FLEUR), tuile(12, TypeTuile.FLEUR));
        jean.setSetEntity(setJean);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(30, TypeTuile.CRANE));
        enchere(manche, jean, 2);
        existe(partie);
        sauvegardeManches();

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "bob");

        assertEquals("ECHOUE", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertFalse(manche.getEstGagnee());
        assertTrue(setJean.getTuileEntities().contains(manche.getTuileEntity()));
    }

    @Test
    public void testRevelerTuilePlusDeTuileChezCeJoueur() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        enchere(manche, jean, 1);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, "jean", "bob"));
        assertEquals("Le joueur n'a plus de tuile à révéler", exception.getMessage());
    }

    @Test
    public void testRevelerTuilePasChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(20, TypeTuile.FLEUR));
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, "bob", "bob"));
        assertEquals("Révélation impossible", exception.getMessage());
    }

    @Test
    public void testRevelerTuileSansDefi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        pose(manche, jean, tuile(10, TypeTuile.FLEUR));
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.revelerTuile(1L, "jean", "jean"));
    }

    @Test
    public void testRevelerTuileMancheTerminee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        manche.setEstEnCours(false);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.revelerTuile(1L, "jean", "jean"));
    }

    @Test
    public void testRevelerTuileJoueurViseHorsPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheEnResolution(partie);
        existe(partie);

        assertThrows(NotFoundException.class, () -> gameService.revelerTuile(1L, "jean", "zoe"));
    }

    @Test
    public void testRevelerTuilePartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        existe(partie);

        assertThrows(NotFoundException.class, () -> gameService.revelerTuile(1L, "jean", "jean"));
    }

    @Test
    public void testQuitterPartieEnCoursEnregistreEvenement() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        EnchereEntity dernierCoup = enchere(manche, bob, 1);
        connecte(lea);
        existe(partie);

        gameService.quitterPartie(1L, "lea");

        ArgumentCaptor<EvenementEntity> evenement = ArgumentCaptor.forClass(EvenementEntity.class);
        verify(evenementRepository).save(evenement.capture());
        assertEquals(lea, evenement.getValue().getMembreEntity());
        assertEquals(dernierCoup, evenement.getValue().getCoupsEntity());
        assertTrue(partie.getEvenementEntities().contains(evenement.getValue()));
        assertTrue(partie.getJoueurs().contains(lea));
    }

    @Test
    public void testQuitterPartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(bob);
        existe(partie);

        gameService.quitterPartie(1L, "bob");

        assertFalse(partie.getJoueurs().contains(bob));
        verify(partieRepository).save(partie);
        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartieNonCommenceeDernierJoueurSupprimeLaPartie() {
        PartieEntity partie = partie(1L, 3, jean);
        connecte(jean);
        existe(partie);

        gameService.quitterPartie(1L, "jean");

        assertTrue(partie.getJoueurs().isEmpty());
        verify(partieRepository).delete(partie);
        verify(partieRepository, never()).save(any(PartieEntity.class));
    }

    @Test
    public void testQuitterPartieTerminee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        mancheAvecTroisTuilesPosees(partie);
        ReflectionTestUtils.setField(partie, "gagnantEntity", jean);
        connecte(bob);
        existe(partie);

        gameService.quitterPartie(1L, "bob");

        assertTrue(partie.getJoueurs().contains(bob));
        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartieJoueurAbsent() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        connecte(lea);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.quitterPartie(1L, "lea"));
        assertEquals("Joueur inexistant", exception.getMessage());
    }

    @Test
    public void testQuitterPartieInexistante() {
        connecte(jean);
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.quitterPartie(9L, "jean"));
    }

    @Test
    public void testQuitterPartieJoueurInconnu() {
        when(membreRepository.existsByPseudo("inconnu")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> gameService.quitterPartie(1L, "inconnu"));
    }
}
