package id.peta.nav.feature.trip

import androidx.compose.runtime.Immutable
import id.peta.nav.data.TripSummary
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

/** Anonymous end-of-trip metrics only; never carries street names or destination addresses. */
@Immutable
data class ArrivalSummaryUiState(
    val locale: AppLocale = AppLocale.ID,
    val durationText: String = "",
    val distanceText: String = "",
    val turnCount: Int = 0,
    val stoppedBy: StoppedBy = StoppedBy.ARRIVED,
    val ramEvicted: Boolean = true,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): ArrivalSummaryUiState = arrivalSummaryUi(
            summary = TripSummary(
                durationMs = 6 * 60_000L,
                distanceMeters = 1_950u,
                turnCount = 4,
                stoppedBy = StoppedBy.ARRIVED,
            ),
            ramEvicted = true,
            locale = locale,
        )
    }
}

internal fun arrivalSummaryUi(
    summary: TripSummary?,
    ramEvicted: Boolean,
    locale: AppLocale,
): ArrivalSummaryUiState = ArrivalSummaryUiState(
    locale = locale,
    durationText = formatDuration(summary?.durationMs ?: 0L, locale),
    distanceText = formatDistance(summary?.distanceMeters ?: 0u, locale),
    turnCount = summary?.turnCount ?: 0,
    stoppedBy = summary?.stoppedBy ?: StoppedBy.ARRIVED,
    ramEvicted = ramEvicted,
)

internal fun formatDuration(durationMs: Long, locale: AppLocale): String {
    val minutes = durationMs / 60_000L
    if (minutes > 0L) {
        return LangProvider.get(LangKeys.TRIP_ARRIVAL_METRIC_DURATION, locale).format(minutes)
    }
    val seconds = durationMs / 1_000L
    return LangProvider.get(LangKeys.TRIP_ARRIVAL_METRIC_DURATION_SEC, locale).format(seconds)
}

/** Anonymous stop reason label key; source-ended keeps its own copy instead of blaming the phone. */
internal fun stoppedByLabelKey(stoppedBy: StoppedBy): LangKeys = when (stoppedBy) {
    StoppedBy.ARRIVED -> LangKeys.TRIP_ARRIVAL_STOPPED_ARRIVED
    StoppedBy.PHONE -> LangKeys.TRIP_ARRIVAL_STOPPED_PHONE
    StoppedBy.WATCH -> LangKeys.TRIP_ARRIVAL_STOPPED_WATCH
    StoppedBy.SOURCE_ENDED -> LangKeys.TRIP_ARRIVAL_STOPPED_SOURCE
}

sealed interface ArrivalSummaryUiAction {
    data object BackToHome : ArrivalSummaryUiAction
}

sealed interface ArrivalSummaryUiEvent {
    data object ReturnHome : ArrivalSummaryUiEvent
}
