package com.example.data.catalog

import com.example.data.model.WorkoutLocation
import kotlin.random.Random

class TipSet(
    val technique: List<String>,
    val erreurs: List<String>,
    val salle: List<String>,
    val maison: List<String>,
)

class PickedTips(val technique: String, val erreur: String, val materiel: String)

/** Conseils propres à chaque exercice. Plusieurs par catégorie : un différent à chaque ouverture. */
object ExerciseTips {

    private val generic = TipSet(
        technique = listOf(
            "Contrôle la descente : 2 à 3 secondes, remonte sans élan.",
            "Expire pendant l'effort, inspire en revenant.",
            "Garde le dos neutre et les abdominaux serrés du début à la fin.",
        ),
        erreurs = listOf(
            "Ne sacrifie pas la forme pour une répétition de plus.",
            "Évite de bloquer brutalement les articulations en haut.",
        ),
        salle = listOf("Règle la charge pour que les 2 dernières répétitions soient difficiles mais propres."),
        maison = listOf("Ralentis le tempo pour augmenter la difficulté sans matériel."),
    )

    private val tips: Map<String, TipSet> = mapOf(
        "bench_press" to TipSet(
            technique = listOf(
                "Omoplates serrées et plaquées sur le banc, poitrine sortie avant de décrocher la barre.",
                "Pieds bien ancrés au sol : la force part des jambes.",
                "Descends la barre au bas des pectoraux, coudes à environ 45° du corps.",
                "Pousse en visualisant que tu t'enfonces dans le banc, pas que tu soulèves la barre.",
            ),
            erreurs = listOf(
                "Fesses qui décollent du banc : réduis la charge.",
                "Coudes à 90° du corps (en T) : c'est dur pour les épaules.",
                "Rebondir sur la poitrine : marque une courte pause en bas.",
            ),
            salle = listOf(
                "Demande à quelqu'un de te parer dès que tu approches de l'échec.",
                "Prends la barre avec les poignets droits, pouce enroulé autour.",
            ),
            maison = listOf(
                "Pompes : corps gainé comme une planche, de la tête aux talons.",
                "Surélève les pieds sur une chaise pour travailler davantage le haut des pectoraux.",
                "Sac à dos lesté sur le dos si 15 pompes propres deviennent faciles.",
            ),
        ),
        "military_press" to TipSet(
            technique = listOf(
                "Fessiers et abdominaux serrés : pas de cambrure pour pousser.",
                "La barre passe près du visage, la tête avance sous elle une fois la barre au-dessus.",
                "Verrouille en haut, bras à côté des oreilles.",
            ),
            erreurs = listOf(
                "Cambrer le bas du dos : tu transformes l'exercice en développé incliné.",
                "Coudes trop en arrière : garde-les légèrement devant la barre.",
            ),
            salle = listOf("Commence léger : les épaules fatiguent vite et pardonnent peu."),
            maison = listOf(
                "Pompes piquées : hanches hautes, tête qui passe entre les bras.",
                "Deux bouteilles d'eau ou un sac à dos pour pousser au-dessus de la tête.",
            ),
        ),
        "lateral_raise" to TipSet(
            technique = listOf(
                "Lève avec les coudes, pas avec les mains : les haltères suivent.",
                "Monte jusqu'à l'horizontale, pas plus haut.",
                "Légère flexion des coudes, bras un peu devant le plan du corps.",
            ),
            erreurs = listOf(
                "Balancer le buste pour monter : baisse la charge.",
                "Hausser les épaules vers les oreilles : garde-les basses.",
            ),
            salle = listOf("Charge légère : 5 à 8 kg suffisent largement pour de bonnes séries."),
            maison = listOf(
                "Bouteilles d'eau de 1,5 L ou sacs remplis : la charge compte moins que le contrôle.",
                "Tempo 1 s en haut, 3 s en bas.",
            ),
        ),
        "bicep_curl" to TipSet(
            technique = listOf(
                "Coudes collés au buste, ils ne bougent pas.",
                "Tourne la paume vers le haut en montant (supination).",
                "Descends complètement pour étirer le biceps à chaque répétition.",
            ),
            erreurs = listOf(
                "Balancer le dos pour lancer la charge : réduis le poids.",
                "Coudes qui partent vers l'avant : le biceps ne travaille plus seul.",
            ),
            salle = listOf("Alterne un bras puis l'autre pour garder une technique parfaite."),
            maison = listOf(
                "Sac à dos chargé de livres tenu par la poignée, ou élastique sous les pieds.",
                "Une bouteille d'eau dans chaque main suffit pour débuter.",
            ),
        ),
        "tricep_ext" to TipSet(
            technique = listOf(
                "Coudes serrés, pointés vers le plafond, qui ne s'écartent pas.",
                "Tends complètement les bras en contractant le triceps une seconde.",
                "Descends lentement derrière la tête sans étirer à la douleur.",
            ),
            erreurs = listOf(
                "Laisser les coudes s'écarter : tu perds la tension sur le triceps.",
                "Cambrer le dos en poussant : serre les abdominaux.",
            ),
            salle = listOf("Tiens un seul haltère à deux mains, paumes sous la tête de l'haltère."),
            maison = listOf(
                "Dips entre deux chaises : descends jusqu'à 90° au coude, pas plus bas.",
                "Pompes diamant : mains en triangle sous la poitrine, coudes le long du corps.",
            ),
        ),
        "squat" to TipSet(
            technique = listOf(
                "Pieds largeur d'épaules, pointes légèrement ouvertes, genoux dans l'axe des pieds.",
                "Assieds-toi entre les jambes, poitrine haute, regard devant.",
                "Pousse le sol avec tout le pied, talons inclus.",
                "Descends au moins jusqu'à la cuisse parallèle au sol si tes hanches le permettent.",
            ),
            erreurs = listOf(
                "Genoux qui rentrent vers l'intérieur : pousse-les vers l'extérieur.",
                "Talons qui décollent : écarte un peu les pieds ou travaille ta mobilité de cheville.",
                "Dos qui s'arrondit en bas : arrête la descente avant ce point.",
            ),
            salle = listOf(
                "Barre sur les trapèzes, pas sur la nuque. Utilise un rack avec sécurités.",
                "Respire un grand coup avant de descendre et garde l'abdomen gonflé.",
            ),
            maison = listOf(
                "Bras tendus devant toi pour t'équilibrer.",
                "Trop facile : squat bulgare, pied arrière posé sur une chaise.",
                "Marque une pause de 2 s en bas pour rendre le squat poids du corps plus dur.",
            ),
        ),
        "leg_press" to TipSet(
            technique = listOf(
                "Genoux orientés comme les pieds, jamais vers l'intérieur.",
                "Bas du dos collé au dossier pendant toute la répétition.",
                "Fentes : grand pas, buste droit, le genou avant ne s'effondre pas vers l'intérieur.",
            ),
            erreurs = listOf(
                "Décoller le bassin du siège en bas du mouvement.",
                "Verrouiller les genoux en haut : garde-les légèrement fléchis.",
            ),
            salle = listOf("Pieds plus hauts sur la plateforme = plus de fessiers et d'ischio-jambiers."),
            maison = listOf(
                "Fentes alternées : descends le genou arrière près du sol sans le poser.",
                "Tiens-toi à un mur au début si l'équilibre manque.",
            ),
        ),
        "deadlift" to TipSet(
            technique = listOf(
                "La barre reste collée aux jambes pendant toute la montée.",
                "Dos plat, poitrine fière : tu charnières au niveau des hanches.",
                "Pousse le sol avec les pieds, ne tire pas avec le dos.",
                "Verrouille les fessiers en haut, sans te pencher en arrière.",
            ),
            erreurs = listOf(
                "Dos qui s'arrondit : baisse la charge immédiatement.",
                "Barre loin des jambes : elle augmente la charge sur le bas du dos.",
            ),
            salle = listOf(
                "Place la barre au-dessus du milieu du pied avant de te pencher.",
                "Garde les omoplates au-dessus de la barre au départ.",
            ),
            maison = listOf(
                "Pont fessier : pieds près des fesses, pousse sur les talons, serre en haut 1 s.",
                "Sac à dos sur les hanches pour augmenter la charge du hip thrust.",
            ),
        ),
        "lat_pulldown" to TipSet(
            technique = listOf(
                "Tire avec les coudes vers les poches, pas avec les mains.",
                "Poitrine sortie vers la barre, très léger recul du buste.",
                "Contrôle la remontée : étire complètement le dos entre les répétitions.",
            ),
            erreurs = listOf(
                "Balancer le buste en arrière pour tirer : baisse la charge.",
                "Tirer derrière la nuque : risque pour les épaules.",
            ),
            salle = listOf("Prise un peu plus large que les épaules, pouces enroulés."),
            maison = listOf(
                "Rowing inversé sous une table solide : corps droit, poitrine vers le bord.",
                "Vérifie la solidité de la table avant de t'y suspendre.",
            ),
        ),
        "barbell_row" to TipSet(
            technique = listOf(
                "Buste incliné à environ 45°, dos plat, genoux souples.",
                "Tire la barre vers le nombril, coudes qui passent près du corps.",
                "Serre les omoplates une seconde en haut.",
            ),
            erreurs = listOf(
                "Se redresser à chaque répétition : tu triches avec le bas du dos.",
                "Arrondir le haut du dos : garde la nuque dans le prolongement.",
            ),
            salle = listOf("Charge modérée : une bonne contraction vaut mieux qu'une grosse barre."),
            maison = listOf(
                "Rowing à un bras avec un sac à dos lourd, main libre sur une chaise.",
                "Tire le sac vers la hanche, pas vers l'épaule.",
            ),
        ),
        "leg_curl" to TipSet(
            technique = listOf(
                "Contracte les ischio-jambiers sans bouger le bassin.",
                "Descends lentement : la phase de retour est la plus efficace.",
            ),
            erreurs = listOf(
                "Décoller les hanches de l'appui : ce sont tes fessiers qui compensent.",
            ),
            salle = listOf("Règle le coussin juste au-dessus des talons."),
            maison = listOf(
                "Pont fessier une jambe : bassin droit, ne laisse pas la hanche tourner.",
                "Glisse les talons sur le sol avec des chaussettes ou une serviette.",
            ),
        ),
        "calf_raise" to TipSet(
            technique = listOf(
                "Amplitude maximale : talon tout en bas, puis tout en haut sur la pointe.",
                "Marque 1 seconde en haut, descends en 3 secondes.",
            ),
            erreurs = listOf(
                "Rebondir en bas : tu perds l'étirement, qui fait la moitié du travail.",
                "Plier les genoux pour aider : garde les jambes tendues.",
            ),
            salle = listOf("Presse ou machine debout : genoux quasiment tendus."),
            maison = listOf(
                "Pointe du pied sur la marche d'un escalier, tiens la rampe.",
                "Unilatéral : une jambe à la fois quand les deux deviennent faciles.",
            ),
        ),
        "crunch_machine" to TipSet(
            technique = listOf(
                "Enroule le buste en rapprochant les côtes du bassin.",
                "Expire à fond en haut pour contracter les abdominaux.",
                "Gainage : coudes sous les épaules, corps aligné, fesses ni hautes ni basses.",
            ),
            erreurs = listOf(
                "Tirer sur la nuque avec les mains.",
                "Creuser le bas du dos en planche : rentre le bassin.",
            ),
            salle = listOf("Charge légère, mouvement lent : les abdominaux n'aiment pas l'élan."),
            maison = listOf(
                "Crunch au sol : pieds posés, bas du dos plaqué, menton légèrement rentré.",
                "Planche : commence par 20 à 30 secondes et progresse de 5 secondes par séance.",
            ),
        ),
        "dips_chest" to TipSet(
            technique = listOf(
                "Penche légèrement le buste vers l'avant pour cibler les pectoraux.",
                "Descends jusqu'à environ 90° au coude, pas plus bas.",
                "Épaules basses, loin des oreilles, poitrine ouverte.",
            ),
            erreurs = listOf(
                "Descendre trop bas : stress important sur l'épaule.",
                "Coudes qui s'écartent trop : garde-les à environ 30-45°.",
            ),
            salle = listOf("Lest à la ceinture seulement quand tu fais 12 répétitions propres."),
            maison = listOf(
                "Pompes serrées : mains rapprochées sous la poitrine.",
                "Deux chaises solides, dos à dos, vérifie qu'elles ne glissent pas.",
            ),
        ),
        "jumping_jacks" to TipSet(
            technique = listOf(
                "Atterris sur l'avant du pied, genoux souples.",
                "Bras tendus au-dessus de la tête, rythme régulier.",
            ),
            erreurs = listOf("Épaules crispées : détends-les et respire régulièrement."),
            salle = listOf("Utilise-les comme échauffement : 2 minutes, avant la première série lourde."),
            maison = listOf(
                "Pas de place pour sauter ? Version sans saut : un pied après l'autre.",
                "Trop facile : burpees contrôlés, en gardant le dos plat.",
            ),
        ),
    )

    fun pick(exerciseId: String, location: WorkoutLocation, seed: Int): PickedTips {
        val set = tips[exerciseId] ?: generic
        val rnd = Random(seed * 31 + exerciseId.hashCode())
        val gear = if (location == WorkoutLocation.SALLE) set.salle else set.maison
        return PickedTips(
            technique = set.technique.random(rnd),
            erreur = set.erreurs.random(rnd),
            materiel = gear.random(rnd),
        )
    }
}
