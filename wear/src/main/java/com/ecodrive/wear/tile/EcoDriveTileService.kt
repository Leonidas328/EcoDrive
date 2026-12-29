package com.ecodrive.wear.tile

import android.graphics.Color
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.ecodrive.wear.data.WearStateRepository
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Glanceable EcoDrive Wear OS Tile showing live Rank, Score, and 1-tap launch.
 */
class EcoDriveTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val state = WearStateRepository.readCached(this)
        val launchAction = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName("com.ecodrive.wear.ui.WearMainActivity")
                    .build()
            )
            .build()

        val clickable = ModifiersBuilders.Clickable.Builder()
            .setId("open_ecodrive")
            .setOnClick(launchAction)
            .build()

        val content = LayoutElementBuilders.Column.Builder()
            .addContent(
                Text.Builder(this, "#${state.currentRank} / ${state.totalDrivers}")
                    .setTypography(Typography.TYPOGRAPHY_DISPLAY3)
                    .setColor(argb(Color.parseColor("#00F08A")))
                    .build()
            )
            .addContent(
                Text.Builder(this, "%,d PTS".format(state.score))
                    .setTypography(Typography.TYPOGRAPHY_TITLE3)
                    .setColor(argb(Color.parseColor("#F5F9FF")))
                    .build()
            )
            .addContent(
                Text.Builder(this, if (state.isActive) "LIVE • BOOST ${state.ecoBoostPct.toInt()}%" else "TAP TO RACE")
                    .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                    .setColor(argb(Color.parseColor("#00E5FF")))
                    .build()
            )
            .build()

        val layout = PrimaryLayout.Builder(requestParams.deviceConfiguration)
            .setContent(content)
            .build()

        val timeline = TimelineBuilders.Timeline.Builder()
            .addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(
                        LayoutElementBuilders.Layout.Builder()
                            .setRoot(
                                LayoutElementBuilders.Box.Builder()
                                    .setModifiers(
                                        ModifiersBuilders.Modifiers.Builder()
                                            .setClickable(clickable)
                                            .build()
                                    )
                                    .addContent(layout)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()

        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(timeline)
            .setFreshnessIntervalMillis(60_000L)
            .build()

        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> {
        return Futures.immediateFuture(
            ResourceBuilders.Resources.Builder()
                .setVersion(RESOURCES_VERSION)
                .build()
        )
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
    }
}
