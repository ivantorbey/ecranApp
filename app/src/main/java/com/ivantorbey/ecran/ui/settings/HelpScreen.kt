package com.ivantorbey.ecran.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivantorbey.ecran.ui.icons.LineIcons
import com.ivantorbey.ecran.ui.theme.BaseText
import com.ivantorbey.ecran.ui.theme.EcranColors
import com.ivantorbey.ecran.ui.theme.EcranTheme
import com.ivantorbey.ecran.ui.theme.LocalAccent

/** Une rubrique du guide : un titre et des points. */
private class HelpSection(val title: String, val points: List<String>)

private val GUIDE = listOf(
    HelpSection(
        "L'écran en un coup d'œil",
        listOf(
            "En haut à gauche : l'heure. En haut à droite : la date, puis les pastilles du jour (pluie prévue, anniversaires).",
            "À gauche : « Aujourd'hui », les prochains événements de l'agenda familial (4 au maximum ; « Journée » pour les événements sans heure).",
            "Au centre : les prochains trains au départ de Golfe-Juan, vers Nice et vers Cannes, puis la météo et la température de la mer.",
            "À droite : le post-it familial, quand il y en a un.",
            "En bas : le verset du jour, l'indicateur « hors ligne » si le réseau manque, et la batterie du téléphone.",
        ),
    ),
    HelpSection(
        "Ouvrir les réglages",
        listOf(
            "Appuyez 3 secondes sur l'heure (de jour comme de nuit). Le bouton retour ou ✕ revient à l'écran.",
            "Le bouton retour ne fait rien sur l'écran principal : c'est voulu, l'app sert d'écran d'accueil.",
        ),
    ),
    HelpSection(
        "Post-it familial",
        listOf(
            "Dans les réglages : écrivez un message (80 caractères au plus), puis « Afficher ». « Effacer » le retire.",
            "Choisissez combien de temps il reste affiché : 12 h, 24 h (par défaut), 48 h ou 7 jours.",
            "Un seul message à la fois : un nouveau remplace l'ancien.",
            "À distance : créez dans Google Agenda un agenda nommé « Post-it ». Le titre d'un événement de cet agenda devient le post-it à son heure de début (minuit pour un événement « toute la journée ») ; supprimer l'événement efface le post-it.",
            "Si un message a aussi été écrit sur l'écran, c'est le plus récent qui s'affiche.",
        ),
    ),
    HelpSection(
        "Agendas et anniversaires",
        listOf(
            "Les agendas Google synchronisés sur le téléphone sont lus directement (autorisez l'accès à l'agenda au premier lancement).",
            "Par défaut, le choix est automatique : « Anniversaires » = agendas dont le nom contient « anniversaire » ou « birthday » ; « Post-it » = nom contenant « post-it » ; « Famille » = tous les autres.",
            "Dans les réglages, cochez vous-même les agendas de chaque rôle ; « Revenir au choix automatique » annule vos choix.",
            "Anniversaires : créez des événements « toute la journée » qui se répètent chaque année. Le jour venu, une pastille avec une bougie affiche le titre de l'événement.",
        ),
    ),
    HelpSection(
        "Trains",
        listOf(
            "Horaires SNCF officiels, avec retards et suppressions en temps réel pour la prochaine heure. Au-delà, l'heure affichée est l'heure prévue.",
            "« vers Nice » : trains vers Antibes, Nice, Monaco, Menton, Vintimille… « vers Cannes » : vers Cannes, Grasse, Toulon, Marseille…",
        ),
    ),
    HelpSection(
        "Météo, pluie et mer",
        listOf(
            "Météo de Golfe-Juan par défaut. Dans les réglages, cherchez une autre ville et touchez-la pour l'afficher ; « Revenir à Golfe-Juan » rétablit la ville d'origine.",
            "Pastille parapluie : la prochaine averse prévue aujourd'hui, avec ses heures. Elle disparaît une fois l'averse passée.",
            "La température de la mer reste celle de la baie de Golfe-Juan ; elle est masquée si la donnée n'est pas disponible.",
        ),
    ),
    HelpSection(
        "Mode nuit",
        listOf(
            "De 23:00 à 06:30 par défaut (réglable dans « Écran ») : fond noir, heure seule en gris très sombre, luminosité minimale.",
            "L'heure se déplace un peu toutes les 10 minutes pour ne pas marquer l'écran. Le mode jour revient tout seul le matin.",
        ),
    ),
    HelpSection(
        "Réglages de l'écran",
        listOf(
            "Couleur d'accent : 6 teintes au choix (orange par défaut).",
            "Afficher ou non le verset, la température de la mer et le post-it.",
            "Tests : « Tester la pluie » et « Tester un anniversaire » affichent des données fictives pendant 5 minutes, pour vérifier l'affichage ; « Arrêter » les retire.",
        ),
    ),
    HelpSection(
        "Batterie et hors ligne",
        listOf(
            "Batterie (en bas à droite) : grise en temps normal, verte en charge, rouge à 20 % ou moins hors charge. Elle est masquée la nuit.",
            "Sans réseau, les dernières données (météo, mer, trains, post-it) restent affichées avec la mention « hors ligne ».",
            "Si le téléphone se verrouille (heures bloquées par Family Link, bouton marche/arrêt), l'écran se rallume tout seul au bout d'une seconde environ. Dans Family Link, l'app doit être toujours autorisée ; dans les paramètres Android, autorisez-la aussi à « Superposition aux autres applis ».",
            "Après une coupure ou un redémarrage, l'écran revient tout seul, à condition que l'app soit l'application d'accueil du téléphone.",
        ),
    ),
)

@Composable
fun HelpScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .background(EcranColors.Background)
            .windowInsetsPadding(WindowInsets.displayCutout)
            .padding(horizontal = 28.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Guide d'utilisation",
                style = BaseText.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(LineIcons.Close, contentDescription = "Fermer", tint = EcranColors.TextPrimary)
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            GUIDE.forEach { section ->
                Column(Modifier.widthIn(max = 820.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        section.title,
                        style = BaseText.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = LocalAccent.current),
                    )
                    section.points.forEach { HelpPoint(it) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HelpPoint(text: String) {
    Row {
        Text("•", style = BaseText.copy(fontSize = 16.sp, color = EcranColors.TextSecondary), modifier = Modifier.width(18.dp))
        Text(text, style = BaseText.copy(fontSize = 16.sp, lineHeight = 22.sp))
    }
}

@Preview(widthDp = 915, heightDp = 412, showBackground = true, backgroundColor = 0xFF0E1014)
@Composable
private fun HelpPreview() {
    EcranTheme { HelpScreen(onClose = {}) }
}
