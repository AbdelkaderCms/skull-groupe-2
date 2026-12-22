package fr.miage.skull.services;

import fr.miage.skull.DTOs.MembreDetailResponseDTO;
import fr.miage.skull.DTOs.UpdateScoreDTO;
import fr.miage.skull.Entities.*;
import fr.miage.skull.Exceptions.ConflictException;
import fr.miage.skull.Exceptions.ForbiddenException;
import fr.miage.skull.Exceptions.InvalidPayloadException;
import fr.miage.skull.Exceptions.NotFoundException;
import fr.miage.skull.Models.EtatMancheData;
import fr.miage.skull.Models.JoueurPartie;
import fr.miage.skull.Models.RevelationData;
import fr.miage.skull.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TestGameService {
    @Mock
    private PartieRepository partieRepository;
    @Mock
    private MancheRepository mancheRepository;
    @Mock
    private EnchereRepository enchereRepository;
    @Mock
    private EvenementRepository evenementRepository;
    @Mock
    private RevelationRepository revelationRepository;
    @Mock
    private TuileRepository tuileRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private IAService iaService;
    @Mock
    private PoseTuileRepository poseTuileRepository;
    @Mock
    private PasseRepository passeRepository;
    @Mock
    private WebClient.Builder builder;
    @Mock
    private WebClient webClient;
    @Mock
    private WebClient.RequestHeadersUriSpec uriSpec;
    @Mock
    private WebClient.RequestHeadersSpec headersSpec;
    @Mock
    private WebClient.ResponseSpec responseSpec;
    @Mock
    private WebClient.RequestBodyUriSpec bodyUriSpec;
    @Mock
    private WebClient.RequestBodySpec bodySpec;

    private GameService gameService;

    private JoueurPartie jean;
    private JoueurPartie bob;
    private JoueurPartie lea;
    private int idCoup;

    @BeforeEach
    public void initialisation() {
        when(builder.baseUrl(anyString())).thenReturn(builder);
        when(builder.build()).thenReturn(webClient);
        gameService = new GameService(partieRepository, mancheRepository, enchereRepository, evenementRepository,
                revelationRepository, tuileRepository, notificationService, iaService, poseTuileRepository,
                passeRepository, builder, "http://player-service");
        jean = new JoueurPartie("jean", 1);
        bob = new JoueurPartie("bob", 2);
        lea = new JoueurPartie("lea", 3);
        idCoup = 100;
    }

    private PartieEntity partie(Long id, int nbJoueurs, JoueurPartie... joueurs) {
        PartieEntity partie = new PartieEntity(nbJoueurs);
        ReflectionTestUtils.setField(partie, "id", id);
        for (JoueurPartie joueur : joueurs) {
            partie.ajoutJoueur(joueur);
        }
        return partie;
    }

    private MancheEntity manche(PartieEntity partie) {
        MancheEntity manche = new MancheEntity();
        manche.setId(5);
        partie.ajoutManche(manche);
        return manche;
    }

    private TuileEntity tuile(Integer id, TypeTuile type) {
        TuileEntity tuile = new TuileEntity();
        tuile.setId(id);
        tuile.setType(type);
        return tuile;
    }

    private PoseTuileEntity pose(MancheEntity manche, JoueurPartie joueur, TuileEntity tuile) {
        PoseTuileEntity pose = new PoseTuileEntity(joueur, tuile);
        pose.setId(idCoup++);
        manche.getCoupEntities().add(pose);
        return pose;
    }

    private void passe(MancheEntity manche, JoueurPartie joueur) {
        PasseEntity passe = new PasseEntity(joueur);
        passe.setId(idCoup++);
        manche.getCoupEntities().add(passe);
    }

    private EnchereEntity enchere(MancheEntity manche, JoueurPartie joueur, int valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setId(idCoup++);
        enchere.setJoueurEntity(joueur);
        manche.getCoupEntities().add(enchere);
        return enchere;
    }

    private void revele(MancheEntity manche, JoueurPartie challenger, PoseTuileEntity pose) {
        RevelationEntity revelation = new RevelationEntity(challenger, pose.getTuileEntity(), pose.getJoueurEntity().getPseudo());
        revelation.setId(idCoup++);
        manche.getCoupEntities().add(revelation);
    }

    private EnchereEntity nouvelleEnchere(String pseudo, Integer valeur) {
        EnchereEntity enchere = new EnchereEntity(valeur);
        enchere.setJoueurEntity(new JoueurPartie(pseudo, 1));
        return enchere;
    }

    private void existe(PartieEntity partie) {
        when(partieRepository.findById(partie.getId())).thenReturn(Optional.of(partie));
    }

    private void membreAvecSet(String pseudo, Integer set) {
        MembreDetailResponseDTO membre = new MembreDetailResponseDTO(1L, pseudo, 0, 0, false, set, Set.of(set));
        doReturn(uriSpec).when(webClient).get();
        doReturn(headersSpec).when(uriSpec).uri(any(Function.class));
        doReturn(responseSpec).when(headersSpec).retrieve();
        doReturn(Mono.just(membre)).when(responseSpec).bodyToMono(MembreDetailResponseDTO.class);
    }

    private void sauvegardeManches() {
        when(mancheRepository.save(any(MancheEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private MancheEntity mancheAvecTroisTuilesPosees(PartieEntity partie) {
        MancheEntity manche = manche(partie);
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        pose(manche, bob, tuile(1, TypeTuile.FLEUR));
        pose(manche, lea, tuile(1, TypeTuile.FLEUR));
        partie.setJoueurCourant("jean");
        return manche;
    }

    private MancheEntity mancheEnResolution(PartieEntity partie) {
        MancheEntity manche = manche(partie);
        partie.setJoueurCourant("jean");
        manche.setJoueurEntity("jean");
        return manche;
    }

    private void mancheTerminee(PartieEntity partie, String challenger, boolean gagnee, Integer tuilePerdue) {
        MancheEntity manche = new MancheEntity();
        manche.setEstEnCours(false);
        manche.setEstGagnee(gagnee);
        manche.setJoueurEntity(challenger);
        if (tuilePerdue != null) {
            manche.setTuileEntity(tuile(tuilePerdue, TypeTuile.FLEUR));
        }
        partie.ajoutManche(manche);
    }

    private void aPerduToutesSesTuiles(PartieEntity partie, String pseudo) {
        for (int id = 0; id < 4; id++) {
            mancheTerminee(partie, pseudo, false, id);
        }
    }

    private void scoreEnvoye() {
        doReturn(bodyUriSpec).when(webClient).patch();
        doReturn(bodySpec).when(bodyUriSpec).uri(any(Function.class));
        doReturn(headersSpec).when(bodySpec).bodyValue(any(UpdateScoreDTO.class));
        doReturn(responseSpec).when(headersSpec).retrieve();
        doReturn(Mono.empty()).when(responseSpec).toBodilessEntity();
    }

    @Test
    public void testRejoindrePartieOK() {
        PartieEntity partie = partie(1L, 3, jean);
        existe(partie);
        membreAvecSet("bob", 9);

        gameService.rejoindrePartie(1L, "bob");

        assertEquals(2, partie.getJoueurs().size());
        assertEquals("bob", partie.getJoueurs().get(1).getPseudo());
        assertEquals(9, partie.getJoueurs().get(1).getSetId());
        assertTrue(partie.getMancheEntities().isEmpty());
        verify(partieRepository).save(partie);
    }

    @Test
    public void testRejoindrePartieDernierePlaceLanceLaPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        existe(partie);
        membreAvecSet("lea", 3);
        sauvegardeManches();

        gameService.rejoindrePartie(1L, "lea");

        assertEquals(3, partie.getJoueurs().size());
        assertEquals("jean", partie.getJoueurCourant());
        assertEquals(1, partie.getMancheEntities().size());
    }

    @Test
    public void testRejoindrePartieDejaDansLaPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        existe(partie);

        gameService.rejoindrePartie(1L, "bob");

        assertEquals(2, partie.getJoueurs().size());
        verify(partieRepository, never()).save(any(PartieEntity.class));
    }

    @Test
    public void testRejoindrePartieComplete() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.rejoindrePartie(1L, "zoe"));
        assertEquals("Partie complète", exception.getMessage());
    }

    @Test
    public void testRejoindrePartieEnCours() {
        PartieEntity partie = partie(1L, 3, jean);
        manche(partie);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.rejoindrePartie(1L, "bob"));
        assertEquals("Partie en cours", exception.getMessage());
    }

    @Test
    public void testRejoindrePartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.rejoindrePartie(9L, "bob"));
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
        existe(partie);
        EnchereEntity enchere = nouvelleEnchere("jean", 1);

        EtatMancheData etat = gameService.encherir(1L, "jean", enchere);

        assertSame(jean, etat.getEnchere().getJoueurEntity());
        assertEquals("bob", partie.getJoueurCourant());
        assertNull(manche.getJoueurEntity());
        assertTrue(manche.getCoupEntities().contains(enchere));
        verify(enchereRepository).save(enchere);
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testEncherirEgaleAuNombreDeTuilesDesigneLeChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        gameService.encherir(1L, "jean", nouvelleEnchere("jean", 3));

        assertEquals("jean", manche.getJoueurEntity());
        assertEquals("jean", partie.getJoueurCourant());
    }

    @Test
    public void testEncherirAuDessusDuNombreDeTuiles() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 4)));
        assertEquals("Enchère impossible", exception.getMessage());
    }

    @Test
    public void testEncherirEgaleAEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 2);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 2)));
    }

    @Test
    public void testEncherirJusteAuDessusDeEnchereCourante() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 1);
        existe(partie);

        EtatMancheData etat = gameService.encherir(1L, "jean", nouvelleEnchere("jean", 2));

        assertEquals(2, etat.getEnchere().getValeur());
    }

    @Test
    public void testEncherirJoueurSuivantSauteCeuxQuiOntPasse() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, bob);
        existe(partie);

        gameService.encherir(1L, "jean", nouvelleEnchere("jean", 1));

        assertEquals("lea", partie.getJoueurCourant());
    }

    @Test
    public void testEncherirPasSonTour() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "bob", nouvelleEnchere("bob", 1)));
        verify(enchereRepository, never()).save(any(EnchereEntity.class));
    }

    @Test
    public void testEncherirPourUnAutreJoueur() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("bob", 1)));
    }

    @Test
    public void testEncherirJoueurQuiAPasse() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        passe(manche, jean);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 1)));
    }

    @Test
    public void testEncherirJoueurHorsPartie() {
        PartieEntity partie = partie(1L, 3, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 1)));
    }

    @Test
    public void testEncherirEncheresTerminees() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        manche.setJoueurEntity("bob");
        existe(partie);

        assertThrows(ConflictException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 1)));
    }

    @Test
    public void testEncherirValeurManquante() {
        assertThrows(InvalidPayloadException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", null)));
    }

    @Test
    public void testEncherirJoueurManquant() {
        assertThrows(InvalidPayloadException.class, () -> gameService.encherir(1L, "jean", new EnchereEntity(1)));
    }

    @Test
    public void testEncherirPartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        existe(partie);

        assertThrows(NotFoundException.class, () -> gameService.encherir(1L, "jean", nouvelleEnchere("jean", 1)));
    }

    @Test
    public void testEncherirPartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.encherir(9L, "jean", nouvelleEnchere("jean", 1)));
    }

    @Test
    public void testRevelerTuileCommenceParLaPileDuChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(2, TypeTuile.FLEUR));
        PoseTuileEntity poseJean = pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        enchere(manche, jean, 2);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertSame(poseJean.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertSame(jean, revelation.getRevelation().getJoueurEntity());
        assertEquals("jean", revelation.getRevelation().getJoueurEntityReveler());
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
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        PoseTuileEntity dessus = pose(manche, jean, tuile(2, TypeTuile.FLEUR));
        enchere(manche, jean, 3);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertSame(dessus.getTuileEntity(), revelation.getRevelation().getTuileEntity());
    }

    @Test
    public void testRevelerTuileChezUnAutreAvantDAvoirViderSaPile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(2, TypeTuile.FLEUR));
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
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
        PoseTuileEntity poseJean = pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        PoseTuileEntity poseBob = pose(manche, bob, tuile(2, TypeTuile.FLEUR));
        enchere(manche, jean, 3);
        revele(manche, jean, poseJean);
        existe(partie);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "bob");

        assertSame(poseBob.getTuileEntity(), revelation.getRevelation().getTuileEntity());
        assertEquals("bob", revelation.getRevelation().getJoueurEntityReveler());
        assertEquals(2, revelation.getFleursRevelees());
        assertEquals("EN_COURS", revelation.getStatut());
    }

    @Test
    public void testRevelerTuileDefiReussi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        enchere(manche, jean, 1);
        existe(partie);
        sauvegardeManches();

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "jean");

        assertEquals("REUSSI", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertTrue(manche.getEstGagnee());
        assertNull(manche.getTuileEntity());
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testRevelerTuileCraneDefiEchoue() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheEnResolution(partie);
        pose(manche, bob, tuile(0, TypeTuile.CRANE));
        enchere(manche, jean, 2);
        TuileEntity tuilePerdue = tuile(3, TypeTuile.FLEUR);
        existe(partie);
        sauvegardeManches();
        when(tuileRepository.getTuileEntitiesById(anyInt())).thenReturn(tuilePerdue);

        RevelationData revelation = gameService.revelerTuile(1L, "jean", "bob");

        assertEquals("ECHOUE", revelation.getStatut());
        assertFalse(manche.getEstEnCours());
        assertFalse(manche.getEstGagnee());
        assertSame(tuilePerdue, manche.getTuileEntity());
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
        pose(manche, bob, tuile(2, TypeTuile.FLEUR));
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.revelerTuile(1L, "bob", "bob"));
        assertEquals("Révélation impossible", exception.getMessage());
    }

    @Test
    public void testRevelerTuileSansDefi() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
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
        existe(partie);

        gameService.quitterPartie(1L, "lea");

        ArgumentCaptor<EvenementEntity> evenement = ArgumentCaptor.forClass(EvenementEntity.class);
        verify(evenementRepository).save(evenement.capture());
        assertEquals("lea", evenement.getValue().getMembreEntity());
        assertEquals(dernierCoup, evenement.getValue().getCoupsEntity());
        assertTrue(partie.getEvenementEntities().contains(evenement.getValue()));
        assertTrue(partie.getJoueurs().contains(lea));
        verify(partieRepository).save(partie);
    }

    @Test
    public void testQuitterPartieNonCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        existe(partie);

        gameService.quitterPartie(1L, "bob");

        assertFalse(partie.getJoueurs().contains(bob));
        verify(partieRepository).save(partie);
        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartieNonCommenceeDernierJoueurSupprimeLaPartie() {
        PartieEntity partie = partie(1L, 3, jean);
        existe(partie);

        gameService.quitterPartie(1L, "jean");

        assertTrue(partie.getJoueurs().isEmpty());
        verify(partieRepository).delete(partie);
        verify(partieRepository, never()).save(any(PartieEntity.class));
    }

    @Test
    public void testQuitterPartieNonCommenceeIlNeRestePlusQueDesIA() {
        PartieEntity partie = partie(1L, 3, new JoueurPartie("AliceIA", 1), jean);
        partie.ajoutJoueurIA("AliceIA");
        existe(partie);

        gameService.quitterPartie(1L, "jean");

        verify(partieRepository).delete(partie);
    }

    @Test
    public void testQuitterPartieTerminee() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        mancheAvecTroisTuilesPosees(partie);
        partie.setGagnantEntity("jean");
        existe(partie);

        gameService.quitterPartie(1L, "bob");

        assertTrue(partie.getJoueurs().contains(bob));
        verify(evenementRepository, never()).save(any(EvenementEntity.class));
    }

    @Test
    public void testQuitterPartieJoueurAbsent() {
        PartieEntity partie = partie(1L, 3, jean, bob);
        existe(partie);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> gameService.quitterPartie(1L, "lea"));
        assertEquals("Joueur inexistant", exception.getMessage());
    }

    @Test
    public void testQuitterPartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.quitterPartie(9L, "jean"));
    }

    @Test
    public void testPoserUneTuileOK() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        partie.setJoueurCourant("jean");
        TuileEntity fleur = tuile(2, TypeTuile.FLEUR);
        existe(partie);
        when(tuileRepository.getTuileEntitiesById(2)).thenReturn(fleur);

        gameService.poserUneTuile(2, "jean", 1L);

        PoseTuileEntity pose = (PoseTuileEntity) manche.getCoupEntities().getLast();
        assertSame(fleur, pose.getTuileEntity());
        assertSame(jean, pose.getJoueurEntity());
        assertEquals("bob", partie.getJoueurCourant());
        verify(poseTuileRepository).save(pose);
        verify(mancheRepository).save(manche);
    }

    @Test
    public void testPoserUneTuileCrane() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        partie.setJoueurCourant("jean");
        existe(partie);
        when(tuileRepository.getTuileEntitiesById(0)).thenReturn(tuile(0, TypeTuile.CRANE));

        gameService.poserUneTuile(0, "jean", 1L);

        assertEquals(1, manche.getCoupEntities().size());
    }

    @Test
    public void testPoserUneTuileDerniereTuile() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        partie.setJoueurCourant("jean");
        existe(partie);
        when(tuileRepository.getTuileEntitiesById(3)).thenReturn(tuile(3, TypeTuile.FLEUR));

        gameService.poserUneTuile(3, "jean", 1L);

        assertEquals(1, manche.getCoupEntities().size());
    }

    @Test
    public void testPoserUneTuileIdentifiantNegatif() {
        assertThrows(InvalidPayloadException.class, () -> gameService.poserUneTuile(-1, "jean", 1L));
    }

    @Test
    public void testPoserUneTuileIdentifiantTropGrand() {
        assertThrows(InvalidPayloadException.class, () -> gameService.poserUneTuile(4, "jean", 1L));
    }

    @Test
    public void testPoserUneTuilePartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.poserUneTuile(1, "jean", 9L));
    }

    @Test
    public void testPoserUneTuilePasSonTour() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        manche(partie);
        partie.setJoueurCourant("jean");
        existe(partie);

        assertThrows(ForbiddenException.class, () -> gameService.poserUneTuile(1, "bob", 1L));
        verify(poseTuileRepository, never()).save(any(PoseTuileEntity.class));
    }

    @Test
    public void testPoserUneTuileDejaPosee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = manche(partie);
        pose(manche, jean, tuile(1, TypeTuile.FLEUR));
        partie.setJoueurCourant("jean");
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.poserUneTuile(1, "jean", 1L));
        assertEquals("Tuile déjà posée", exception.getMessage());
    }

    @Test
    public void testPoserUneTuileDejaPerdue() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheTerminee(partie, "jean", false, 1);
        manche(partie);
        partie.setJoueurCourant("jean");
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.poserUneTuile(1, "jean", 1L));
        assertEquals("Tuile déjà perdue", exception.getMessage());
    }

    @Test
    public void testPoserUneTuilePendantLesEncheres() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, lea, 1);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.poserUneTuile(2, "jean", 1L));
        assertEquals("Enchere en cours", exception.getMessage());
    }

    @Test
    public void testPasserSonTourOK() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, jean, 1);
        partie.setJoueurCourant("bob");
        existe(partie);

        gameService.passerSonTour("bob", 1L);

        PasseEntity passe = (PasseEntity) manche.getCoupEntities().getLast();
        assertSame(bob, passe.getJoueurEntity());
        assertEquals("lea", partie.getJoueurCourant());
        assertNull(manche.getJoueurEntity());
        verify(passeRepository).save(passe);
    }

    @Test
    public void testPasserSonTourToutLeMondeAPasseDesigneLeChallenger() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, jean, 1);
        passe(manche, bob);
        partie.setJoueurCourant("lea");
        existe(partie);

        gameService.passerSonTour("lea", 1L);

        assertEquals("jean", manche.getJoueurEntity());
        assertEquals("jean", partie.getJoueurCourant());
    }

    @Test
    public void testPasserSonTourPasSonTour() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        MancheEntity manche = mancheAvecTroisTuilesPosees(partie);
        enchere(manche, jean, 1);
        partie.setJoueurCourant("bob");
        existe(partie);

        assertThrows(ForbiddenException.class, () -> gameService.passerSonTour("lea", 1L));
        verify(passeRepository, never()).save(any(PasseEntity.class));
    }

    @Test
    public void testPasserSonTourSansEnchere() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheAvecTroisTuilesPosees(partie);
        existe(partie);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> gameService.passerSonTour("jean", 1L));
        assertEquals("Aucune enchere en cours", exception.getMessage());
    }

    @Test
    public void testPasserSonTourPartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.passerSonTour("jean", 9L));
    }

    @Test
    public void testGagnantAucunGagnant() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheTerminee(partie, "jean", true, null);

        assertNull(gameService.getGagnant(partie));
    }

    @Test
    public void testGagnantDeuxManchesGagnees() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheTerminee(partie, "jean", true, null);
        mancheTerminee(partie, "bob", false, 2);
        mancheTerminee(partie, "jean", true, null);

        assertEquals("jean", gameService.getGagnant(partie));
    }

    @Test
    public void testGagnantDernierJoueurAvecDesTuiles() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        aPerduToutesSesTuiles(partie, "bob");
        aPerduToutesSesTuiles(partie, "lea");

        assertEquals("jean", gameService.getGagnant(partie));
    }

    @Test
    public void testGagnantDeuxJoueursOntEncoreDesTuiles() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        aPerduToutesSesTuiles(partie, "lea");

        assertNull(gameService.getGagnant(partie));
    }

    @Test
    public void testFinPartieMembreGagnant() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        scoreEnvoye();

        gameService.finPartie(partie, "jean");

        assertEquals("jean", partie.getGagnant());
        assertEquals(100, partie.getPointGagne());
        assertEquals(100, partie.getMonnaieGagne());
        verify(bodySpec).bodyValue(any(UpdateScoreDTO.class));
        verify(partieRepository).save(partie);
    }

    @Test
    public void testFinPartieIAGagnante() {
        PartieEntity partie = partie(1L, 3, new JoueurPartie("AliceIA", 1), jean, bob);
        partie.ajoutJoueurIA("AliceIA");

        gameService.finPartie(partie, "AliceIA");

        assertEquals("AliceIA", partie.getGagnant());
        verify(webClient, never()).patch();
    }

    @Test
    public void testFinMancheSansGagnantLanceUneNouvelleManche() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheTerminee(partie, "jean", true, null);
        partie.setJoueurCourant("jean");
        sauvegardeManches();

        gameService.finManche(partie);

        assertEquals(2, partie.getMancheEntities().size());
        assertTrue(partie.getMancheEntities().getLast().getEstEnCours());
        assertNull(partie.getGagnant());
    }

    @Test
    public void testFinMancheAvecGagnantTerminePartie() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        mancheTerminee(partie, "jean", true, null);
        mancheTerminee(partie, "jean", true, null);
        partie.setJoueurCourant("jean");
        scoreEnvoye();

        gameService.finManche(partie);

        assertEquals("jean", partie.getGagnant());
        assertEquals(2, partie.getMancheEntities().size());
    }

    @Test
    public void testDemarrerPartie() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        sauvegardeManches();

        gameService.demarrer(partie);

        assertEquals("jean", partie.getJoueurCourant());
        assertEquals(1, partie.getMancheEntities().size());
    }

    @Test
    public void testDemarrerPartieDejaCommencee() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        manche(partie);

        gameService.demarrer(partie);

        assertEquals(1, partie.getMancheEntities().size());
        verify(partieRepository, never()).save(any(PartieEntity.class));
    }

    @Test
    public void testNouvelleMancheSauteLeJoueurElimine() {
        PartieEntity partie = partie(1L, 3, jean, bob, lea);
        aPerduToutesSesTuiles(partie, "bob");
        partie.setJoueurCourant("bob");
        sauvegardeManches();

        gameService.nouvelleManche(partie);

        assertEquals("lea", partie.getJoueurCourant());
    }

    @Test
    public void testConsulterToutesPartiesSeulementEnAttente() {
        PartieEntity enAttente = partie(1L, 3, jean);
        PartieEntity enCours = partie(2L, 3, jean, bob, lea);
        manche(enCours);
        when(partieRepository.findAll()).thenReturn(List.of(enAttente, enCours));

        assertEquals(List.of(enAttente), gameService.consulterToutesParties());
    }

    @Test
    public void testConsulterPartie() {
        PartieEntity partie = partie(1L, 3, jean);
        existe(partie);

        assertSame(partie, gameService.consulterPartie(1L));
    }

    @Test
    public void testConsulterPartieInexistante() {
        when(partieRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> gameService.consulterPartie(9L));
    }
}
