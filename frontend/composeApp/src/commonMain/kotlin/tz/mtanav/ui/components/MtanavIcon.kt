package tz.mtanav.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun buildOutlineSvgIcon(
    name: String,
    vararg pathStrings: String
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
    pathStrings.forEach { d ->
        builder.addPath(
            pathData = addPathNodes(d),
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return builder.build()
}

private fun buildSvgIcon(
    name: String,
    pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
): ImageVector {
    return ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = SolidColor(Color.White),
        pathBuilder = pathBuilder
    ).build()
}

object MtanavIcons {
    val Search: ImageVector = buildSvgIcon("Search") {
        moveTo(15.5f, 14f)
        horizontalLineTo(14.71f)
        lineTo(14.43f, 13.73f)
        curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
        curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
        curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f)
        curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
        curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f)
        lineTo(14.01f, 14.71f)
        verticalLineTo(15.5f)
        lineTo(19f, 20.49f)
        lineTo(20.49f, 19f)
        lineTo(15.5f, 14f)
        close()
        moveTo(9.5f, 14f)
        curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
        curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
        curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f)
        curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f)
        close()
    }

    val Close: ImageVector = buildSvgIcon("Close") {
        moveTo(19f, 6.41f)
        lineTo(17.59f, 5f)
        lineTo(12f, 10.59f)
        lineTo(6.41f, 5f)
        lineTo(5f, 6.41f)
        lineTo(10.59f, 12f)
        lineTo(5f, 17.59f)
        lineTo(6.41f, 19f)
        lineTo(12f, 13.41f)
        lineTo(17.59f, 19f)
        lineTo(19f, 17.59f)
        lineTo(13.41f, 12f)
        close()
    }

    val Clear: ImageVector = Close

    val Menu: ImageVector = buildSvgIcon("Menu") {
        moveTo(3f, 18f)
        horizontalLineTo(21f)
        verticalLineTo(16f)
        horizontalLineTo(3f)
        verticalLineTo(18f)
        close()
        moveTo(3f, 13f)
        horizontalLineTo(21f)
        verticalLineTo(11f)
        horizontalLineTo(3f)
        verticalLineTo(13f)
        close()
        moveTo(3f, 6f)
        verticalLineTo(8f)
        horizontalLineTo(21f)
        verticalLineTo(6f)
        horizontalLineTo(3f)
        close()
    }

    val ArrowBack: ImageVector = buildSvgIcon("ArrowBack") {
        moveTo(20f, 11f)
        horizontalLineTo(7.83f)
        lineTo(13.42f, 5.41f)
        lineTo(12f, 4f)
        lineTo(4f, 12f)
        lineTo(12f, 20f)
        lineTo(13.41f, 18.59f)
        lineTo(7.83f, 13f)
        horizontalLineTo(20f)
        verticalLineTo(11f)
        close()
    }

    val ArrowForward: ImageVector = buildSvgIcon("ArrowForward") {
        moveTo(12f, 4f)
        lineTo(10.59f, 5.41f)
        lineTo(16.17f, 11f)
        horizontalLineTo(4f)
        verticalLineTo(13f)
        horizontalLineTo(16.17f)
        lineTo(10.59f, 18.59f)
        lineTo(12f, 20f)
        lineTo(20f, 12f)
        close()
    }

    val ShoppingCart: ImageVector = buildSvgIcon("ShoppingCart") {
        moveTo(7f, 18f)
        curveTo(5.9f, 18f, 5.01f, 18.9f, 5.01f, 20f)
        curveTo(5.01f, 21.1f, 5.9f, 22f, 7f, 22f)
        curveTo(8.1f, 22f, 9f, 21.1f, 9f, 20f)
        curveTo(9f, 18.9f, 8.1f, 18f, 7f, 18f)
        close()
        moveTo(1f, 2f)
        verticalLineTo(4f)
        horizontalLineTo(3f)
        lineTo(6.6f, 11.59f)
        lineTo(5.25f, 14.04f)
        curveTo(5.09f, 14.32f, 5f, 14.65f, 5f, 15f)
        curveTo(5f, 16.1f, 5.9f, 17f, 7f, 17f)
        horizontalLineTo(19f)
        verticalLineTo(15f)
        horizontalLineTo(7.42f)
        curveTo(7.28f, 15f, 7.17f, 14.89f, 7.17f, 14.75f)
        lineTo(7.2f, 14.63f)
        lineTo(8.1f, 13f)
        horizontalLineTo(15.55f)
        curveTo(16.3f, 13f, 16.96f, 12.59f, 17.3f, 11.97f)
        lineTo(20.88f, 5.48f)
        curveTo(20.96f, 5.34f, 21f, 5.17f, 21f, 5f)
        curveTo(21f, 4.45f, 20.55f, 4f, 20f, 4f)
        horizontalLineTo(5.21f)
        lineTo(4.27f, 2f)
        close()
        moveTo(17f, 18f)
        curveTo(15.9f, 18f, 15.01f, 18.9f, 15.01f, 20f)
        curveTo(15.01f, 21.1f, 15.9f, 22f, 17f, 22f)
        curveTo(18.1f, 22f, 19f, 21.1f, 19f, 20f)
        curveTo(19f, 18.9f, 18.1f, 18f, 17f, 18f)
        close()
    }

    val ShoppingBag: ImageVector = buildOutlineSvgIcon(
        "ShoppingBag",
        "M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z",
        "M3 6h18",
        "M16 10a4 4 0 0 1-8 0"
    )

    val ExpandMore: ImageVector = buildOutlineSvgIcon(
        "ExpandMore",
        "M6 9l6 6 6-6"
    )

    val ExpandLess: ImageVector = buildOutlineSvgIcon(
        "ExpandLess",
        "M18 15l-6-6-6 6"
    )

    val VerifiedShield: ImageVector = buildOutlineSvgIcon(
        "VerifiedShield",
        "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z",
        "M9 12l2 2 4-4"
    )

    val Storefront: ImageVector = buildSvgIcon("Storefront") {
        moveTo(10f, 20f)
        verticalLineTo(14f)
        horizontalLineTo(14f)
        verticalLineTo(20f)
        horizontalLineTo(19f)
        verticalLineTo(12f)
        horizontalLineTo(22f)
        lineTo(12f, 3f)
        lineTo(2f, 12f)
        horizontalLineTo(5f)
        verticalLineTo(20f)
        close()
    }

    val Store: ImageVector = buildSvgIcon("Store") {
        // Top awning bar
        moveTo(20f, 4f)
        horizontalLineTo(4f)
        verticalLineTo(6f)
        horizontalLineTo(20f)
        verticalLineTo(4f)
        close()
        // Awning and body (CCW)
        moveTo(21f, 14f)
        verticalLineTo(12f)
        lineTo(20f, 7f)
        horizontalLineTo(4f)
        lineTo(3f, 12f)
        verticalLineTo(14f)
        horizontalLineTo(4f)
        verticalLineTo(20f)
        horizontalLineTo(14f)
        verticalLineTo(14f)
        horizontalLineTo(18f)
        verticalLineTo(20f)
        horizontalLineTo(20f)
        verticalLineTo(14f)
        horizontalLineTo(21f)
        close()
        // Window cutout (CW, opposite winding so NonZero cuts out cleanly)
        moveTo(12f, 18f)
        horizontalLineTo(6f)
        verticalLineTo(14f)
        horizontalLineTo(12f)
        verticalLineTo(18f)
        close()
    }
    
    val ViewModule: ImageVector = buildSvgIcon("ViewModule") {
        moveTo(4f, 11f)
        horizontalLineTo(9f)
        verticalLineTo(5f)
        horizontalLineTo(4f)
        verticalLineTo(11f)
        close()
        moveTo(4f, 18f)
        horizontalLineTo(9f)
        verticalLineTo(12f)
        horizontalLineTo(4f)
        verticalLineTo(18f)
        close()
        moveTo(10f, 18f)
        horizontalLineTo(15f)
        verticalLineTo(12f)
        horizontalLineTo(10f)
        verticalLineTo(18f)
        close()
        moveTo(16f, 18f)
        horizontalLineTo(21f)
        verticalLineTo(12f)
        horizontalLineTo(16f)
        verticalLineTo(18f)
        close()
        moveTo(10f, 11f)
        horizontalLineTo(15f)
        verticalLineTo(5f)
        horizontalLineTo(10f)
        verticalLineTo(11f)
        close()
        moveTo(16f, 5f)
        verticalLineTo(11f)
        horizontalLineTo(21f)
        verticalLineTo(5f)
        horizontalLineTo(16f)
        close()
    }

    val LocationOn: ImageVector = buildSvgIcon("LocationOn") {
        moveTo(12f, 2f)
        curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
        curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
        curveTo(12f, 22f, 19f, 14.25f, 19f, 9f)
        curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
        close()
        moveTo(12f, 11.5f)
        curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
        curveTo(9.5f, 7.62f, 10.62f, 6.5f, 12f, 6.5f)
        curveTo(13.38f, 6.5f, 14.5f, 7.62f, 14.5f, 9f)
        curveTo(14.5f, 10.38f, 13.38f, 11.5f, 12f, 11.5f)
        close()
    }

    val Phone: ImageVector = buildSvgIcon("Phone") {
        moveTo(6.62f, 10.79f)
        curveTo(8.06f, 13.62f, 10.38f, 15.94f, 13.21f, 17.38f)
        lineTo(15.41f, 15.18f)
        curveTo(15.69f, 14.9f, 16.08f, 14.82f, 16.43f, 14.93f)
        curveTo(17.55f, 15.3f, 18.75f, 15.5f, 20f, 15.5f)
        curveTo(20.55f, 15.5f, 21f, 15.95f, 21f, 16.5f)
        verticalLineTo(20f)
        curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
        curveTo(9.5f, 21f, 3f, 14.5f, 3f, 4f)
        curveTo(3f, 3.45f, 3.45f, 3f, 4f, 3f)
        horizontalLineTo(7.5f)
        curveTo(8.05f, 3f, 8.5f, 3.45f, 8.5f, 4f)
        curveTo(8.5f, 5.25f, 8.7f, 6.45f, 9.07f, 7.57f)
        curveTo(9.18f, 7.92f, 9.1f, 8.31f, 8.82f, 8.59f)
        lineTo(6.62f, 10.79f)
        close()
    }

    /** Compass icon for the mobile Explore tab. */
    val Explore: ImageVector = ImageVector.Builder(
        name = "Explore",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes("M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-5.5-2.5l7.51-3.49L17.5 6.5 9.99 9.99 6.5 17.5zm5.5-6.6c.61 0 1.1.49 1.1 1.1s-.49 1.1-1.1 1.1-1.1-.49-1.1-1.1.49-1.1 1.1-1.1z"),
        fill = SolidColor(Color.White)
    ).build()

    /** Monetization coin icon for Earn Money card & Earn tab. */
    val Monetization: ImageVector = ImageVector.Builder(
        name = "Monetization",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes("M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1.41 16.09V20h-2.67v-1.93c-1.71-.36-3.16-1.46-3.27-3.4h1.96c.1 1.05.82 1.87 2.65 1.87 1.96 0 2.4-.98 2.4-1.59 0-.83-.44-1.61-2.67-2.14-2.48-.6-4.18-1.62-4.18-3.67 0-1.72 1.39-2.84 3.11-3.21V4h2.67v1.95c1.86.45 2.79 1.86 2.85 3.39H14.3c-.05-1.11-.64-1.87-2.22-1.87-1.5 0-2.4.68-2.4 1.64 0 .84.65 1.39 2.67 1.91s4.18 1.39 4.18 3.91c-.01 1.83-1.38 2.83-3.12 3.16z"),
        fill = SolidColor(Color.White)
    ).build()

    /** Speech bubble used for the WhatsApp action buttons. */
    val Chat: ImageVector = ImageVector.Builder(
        name = "Chat",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes("M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM6 9h12v2H6V9zm8 5H6v-2h8v2zm4-6H6V6h12v2z"),
        fill = SolidColor(Color.White)
    ).build()

    val Email: ImageVector = buildSvgIcon("Email") {
        moveTo(20f, 4f)
        horizontalLineTo(4f)
        curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
        lineTo(2f, 18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
        horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
        verticalLineTo(6f)
        curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
        close()
        moveTo(20f, 8f)
        lineTo(12f, 13f)
        lineTo(4f, 8f)
        verticalLineTo(6f)
        lineTo(12f, 11f)
        lineTo(20f, 6f)
        verticalLineTo(8f)
        close()
    }

    val LocalShipping: ImageVector = ShoppingCart

    val Work: ImageVector = buildSvgIcon("Work") {
        moveTo(20f, 6f)
        horizontalLineTo(16f)
        verticalLineTo(4f)
        curveTo(16f, 2.89f, 15.11f, 2f, 14f, 2f)
        horizontalLineTo(10f)
        curveTo(8.89f, 2f, 8f, 2.89f, 8f, 4f)
        verticalLineTo(6f)
        horizontalLineTo(4f)
        curveTo(2.89f, 6f, 2.01f, 6.89f, 2.01f, 8f)
        lineTo(2f, 19f)
        curveTo(2f, 20.11f, 2.89f, 21f, 4f, 21f)
        horizontalLineTo(20f)
        curveTo(21.11f, 21f, 22f, 20.11f, 22f, 19f)
        verticalLineTo(8f)
        curveTo(22f, 6.89f, 21.11f, 6f, 20f, 6f)
        close()
        moveTo(14f, 6f)
        horizontalLineTo(10f)
        verticalLineTo(4f)
        horizontalLineTo(14f)
        verticalLineTo(6f)
        close()
    }

    val LocalOffer: ImageVector = buildSvgIcon("LocalOffer") {
        moveTo(21.41f, 11.58f)
        lineTo(12.41f, 2.58f)
        curveTo(12.05f, 2.22f, 11.55f, 2f, 11f, 2f)
        horizontalLineTo(4f)
        curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
        verticalLineTo(11f)
        curveTo(2f, 11.55f, 2.22f, 12.05f, 2.59f, 12.42f)
        lineTo(11.59f, 21.42f)
        curveTo(11.95f, 21.78f, 12.45f, 22f, 13f, 22f)
        curveTo(13.55f, 22f, 14.05f, 21.78f, 14.41f, 21.41f)
        lineTo(21.41f, 14.41f)
        curveTo(21.78f, 14.05f, 22f, 13.55f, 22f, 13f)
        curveTo(22f, 12.45f, 21.77f, 11.94f, 21.41f, 11.58f)
        close()
        moveTo(5.5f, 7f)
        curveTo(4.67f, 7f, 4f, 6.33f, 4f, 5.5f)
        curveTo(4f, 4.67f, 4.67f, 4f, 5.5f, 4f)
        curveTo(6.33f, 4f, 7f, 4.67f, 7f, 5.5f)
        curveTo(7f, 6.33f, 6.33f, 7f, 5.5f, 7f)
        close()
    }

    val Star: ImageVector = buildSvgIcon("Star") {
        moveTo(12f, 17.27f)
        lineTo(18.18f, 21f)
        lineTo(16.54f, 13.97f)
        lineTo(22f, 9.24f)
        lineTo(14.81f, 8.63f)
        lineTo(12f, 2f)
        lineTo(9.19f, 8.63f)
        lineTo(2f, 9.24f)
        lineTo(7.46f, 13.97f)
        lineTo(5.82f, 21f)
        close()
    }

    val FilterList: ImageVector = buildSvgIcon("FilterList") {
        moveTo(10f, 18f)
        horizontalLineTo(14f)
        verticalLineTo(16f)
        horizontalLineTo(10f)
        verticalLineTo(18f)
        close()
        moveTo(3f, 6f)
        verticalLineTo(8f)
        horizontalLineTo(21f)
        verticalLineTo(6f)
        horizontalLineTo(3f)
        close()
        moveTo(6f, 13f)
        horizontalLineTo(18f)
        verticalLineTo(11f)
        horizontalLineTo(6f)
        verticalLineTo(13f)
        close()
    }

    val Person: ImageVector = buildSvgIcon("Person") {
        moveTo(12f, 12f)
        curveTo(14.21f, 12f, 16f, 10.21f, 16f, 8f)
        curveTo(16f, 5.79f, 14.21f, 4f, 12f, 4f)
        curveTo(9.79f, 4f, 8f, 5.79f, 8f, 8f)
        curveTo(8f, 10.21f, 9.79f, 12f, 12f, 12f)
        close()
        moveTo(12f, 14f)
        curveTo(9.33f, 14f, 4f, 15.34f, 4f, 18f)
        verticalLineTo(20f)
        horizontalLineTo(20f)
        verticalLineTo(18f)
        curveTo(20f, 15.34f, 14.67f, 14f, 12f, 14f)
        close()
    }

    val Lock: ImageVector = buildSvgIcon("Lock") {
        moveTo(18f, 8f)
        horizontalLineTo(17f)
        verticalLineTo(6f)
        curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
        curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f)
        verticalLineTo(8f)
        horizontalLineTo(6f)
        curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f)
        verticalLineTo(20f)
        curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
        horizontalLineTo(18f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
        verticalLineTo(10f)
        curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f)
        close()
        moveTo(12f, 17f)
        curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
        curveTo(10f, 13.9f, 10.9f, 13f, 12f, 13f)
        curveTo(13.1f, 13f, 14f, 13.9f, 14f, 15f)
        curveTo(14f, 16.1f, 13.1f, 17f, 12f, 17f)
        close()
        moveTo(15.1f, 8f)
        horizontalLineTo(8.9f)
        verticalLineTo(6f)
        curveTo(8.9f, 4.29f, 10.29f, 2.9f, 12f, 2.9f)
        curveTo(13.71f, 2.9f, 15.1f, 4.29f, 15.1f, 6f)
        verticalLineTo(8f)
        close()
    }

    val ExitToApp: ImageVector = buildSvgIcon("ExitToApp") {
        moveTo(10.09f, 15.59f)
        lineTo(11.5f, 17f)
        lineTo(16.5f, 12f)
        lineTo(11.5f, 7f)
        lineTo(10.09f, 8.41f)
        lineTo(12.67f, 11f)
        horizontalLineTo(3f)
        verticalLineTo(13f)
        horizontalLineTo(12.67f)
        lineTo(10.09f, 15.59f)
        close()
        moveTo(19f, 3f)
        horizontalLineTo(5f)
        curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
        verticalLineTo(9f)
        horizontalLineTo(5f)
        verticalLineTo(5f)
        horizontalLineTo(19f)
        verticalLineTo(19f)
        horizontalLineTo(5f)
        verticalLineTo(15f)
        horizontalLineTo(3f)
        verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
        horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
        verticalLineTo(5f)
        curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
        close()
    }

    val Check: ImageVector = buildSvgIcon("Check") {
        moveTo(9f, 16.17f)
        lineTo(4.83f, 12f)
        lineTo(3.41f, 13.41f)
        lineTo(9f, 19f)
        lineTo(21f, 7f)
        lineTo(19.59f, 5.59f)
        close()
    }

    val CheckCircle: ImageVector = buildSvgIcon("CheckCircle") {
        moveTo(12f, 2f)
        curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
        close()
        moveTo(10f, 17f)
        lineTo(5f, 12f)
        lineTo(6.41f, 10.59f)
        lineTo(10f, 14.17f)
        lineTo(17.59f, 6.58f)
        lineTo(19f, 8f)
        lineTo(10f, 17f)
        close()
    }

    val Build: ImageVector = buildSvgIcon("Build") {
        moveTo(19.43f, 12.98f)
        curveTo(19.47f, 12.66f, 19.5f, 12.34f, 19.5f, 12f)
        curveTo(19.5f, 11.66f, 19.47f, 11.34f, 19.43f, 11.02f)
        lineTo(21.54f, 9.37f)
        curveTo(21.73f, 9.22f, 21.78f, 8.95f, 21.66f, 8.73f)
        lineTo(19.66f, 5.27f)
        curveTo(19.54f, 5.05f, 19.27f, 4.97f, 19.05f, 5.05f)
        lineTo(16.56f, 6.05f)
        curveTo(16.04f, 5.65f, 15.48f, 5.32f, 14.87f, 5.07f)
        lineTo(14.49f, 2.42f)
        curveTo(14.46f, 2.18f, 14.25f, 2f, 14f, 2f)
        horizontalLineTo(10f)
        curveTo(9.75f, 2f, 9.54f, 2.18f, 9.51f, 2.42f)
        lineTo(9.13f, 5.07f)
        curveTo(8.52f, 5.32f, 7.96f, 5.66f, 7.44f, 6.05f)
        lineTo(4.95f, 5.05f)
        curveTo(4.72f, 4.96f, 4.46f, 5.05f, 4.34f, 5.27f)
        lineTo(2.34f, 8.73f)
        curveTo(2.21f, 8.95f, 2.27f, 9.22f, 2.46f, 9.37f)
        lineTo(4.57f, 11.02f)
        curveTo(4.53f, 11.34f, 4.5f, 11.67f, 4.5f, 12f)
        curveTo(4.5f, 12.33f, 4.53f, 12.66f, 4.57f, 12.98f)
        lineTo(2.46f, 14.63f)
        curveTo(2.27f, 14.78f, 2.21f, 15.05f, 2.34f, 15.27f)
        lineTo(4.34f, 18.73f)
        curveTo(4.46f, 18.95f, 4.73f, 19.03f, 4.95f, 18.95f)
        lineTo(7.44f, 17.95f)
        curveTo(7.96f, 18.35f, 8.52f, 18.68f, 9.13f, 18.93f)
        lineTo(9.51f, 21.58f)
        curveTo(9.54f, 21.82f, 9.75f, 22f, 10f, 22f)
        horizontalLineTo(14f)
        curveTo(14.25f, 22f, 14.46f, 21.82f, 14.49f, 21.58f)
        lineTo(14.87f, 18.93f)
        curveTo(15.48f, 18.68f, 16.04f, 18.34f, 16.56f, 17.95f)
        lineTo(19.05f, 18.95f)
        curveTo(19.28f, 19.04f, 19.54f, 18.95f, 19.66f, 18.73f)
        lineTo(21.66f, 15.27f)
        curveTo(21.78f, 15.05f, 21.73f, 14.78f, 21.54f, 14.63f)
        lineTo(19.43f, 12.98f)
        close()
        moveTo(12f, 15.5f)
        curveTo(10.07f, 15.5f, 8.5f, 13.93f, 8.5f, 12f)
        curveTo(8.5f, 10.07f, 10.07f, 8.5f, 12f, 8.5f)
        curveTo(13.93f, 8.5f, 15.5f, 10.07f, 15.5f, 12f)
        curveTo(15.5f, 13.93f, 13.93f, 15.5f, 12f, 15.5f)
        close()
    }

    val Language: ImageVector = buildSvgIcon("Language") {
        moveTo(11.99f, 2f)
        curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f)
        close()
        moveTo(18.92f, 8f)
        horizontalLineTo(15.78f)
        curveTo(15.42f, 6.15f, 14.8f, 4.41f, 13.96f, 3.01f)
        curveTo(16.27f, 3.82f, 18.1f, 5.64f, 18.92f, 8f)
        close()
    }
    val Map: ImageVector = LocationOn
    val Navigation: ImageVector = LocationOn

    val Add: ImageVector = buildSvgIcon("Add") {
        moveTo(19f, 13f)
        horizontalLineTo(13f)
        verticalLineTo(19f)
        horizontalLineTo(11f)
        verticalLineTo(13f)
        horizontalLineTo(5f)
        verticalLineTo(11f)
        horizontalLineTo(11f)
        verticalLineTo(5f)
        horizontalLineTo(13f)
        verticalLineTo(11f)
        horizontalLineTo(19f)
        verticalLineTo(13f)
        close()
    }

    val Delete: ImageVector = buildSvgIcon("Delete") {
        moveTo(6f, 19f)
        curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
        horizontalLineTo(16f)
        curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
        verticalLineTo(7f)
        horizontalLineTo(6f)
        verticalLineTo(19f)
        close()
        moveTo(19f, 4f)
        horizontalLineTo(15.5f)
        lineTo(14.5f, 3f)
        horizontalLineTo(9.5f)
        lineTo(8.5f, 4f)
        horizontalLineTo(5f)
        verticalLineTo(6f)
        horizontalLineTo(19f)
        verticalLineTo(4f)
        close()
    }

    val Edit: ImageVector = buildSvgIcon("Edit") {
        moveTo(3f, 17.25f)
        verticalLineTo(21f)
        horizontalLineTo(6.75f)
        lineTo(17.81f, 9.94f)
        lineTo(14.06f, 6.19f)
        lineTo(3f, 17.25f)
        close()
        moveTo(20.71f, 7.04f)
        curveTo(21.1f, 6.65f, 21.1f, 6.02f, 20.71f, 5.63f)
        lineTo(18.37f, 3.29f)
        curveTo(17.98f, 2.9f, 17.35f, 2.9f, 16.96f, 3.29f)
        lineTo(15.13f, 5.12f)
        lineTo(18.88f, 8.87f)
        lineTo(20.71f, 7.04f)
        close()
    }

    val Send: ImageVector = buildSvgIcon("Send") {
        moveTo(2.01f, 21f)
        lineTo(23f, 12f)
        lineTo(2.01f, 3f)
        lineTo(2f, 10f)
        lineTo(17f, 12f)
        lineTo(2f, 14f)
        close()
    }

    val List: ImageVector = buildSvgIcon("List") {
        moveTo(3f, 13f)
        horizontalLineTo(5f)
        verticalLineTo(11f)
        horizontalLineTo(3f)
        verticalLineTo(13f)
        close()
        moveTo(3f, 17f)
        horizontalLineTo(5f)
        verticalLineTo(15f)
        horizontalLineTo(3f)
        verticalLineTo(17f)
        close()
        moveTo(3f, 9f)
        horizontalLineTo(5f)
        verticalLineTo(7f)
        horizontalLineTo(3f)
        verticalLineTo(9f)
        close()
        moveTo(7f, 13f)
        horizontalLineTo(21f)
        verticalLineTo(11f)
        horizontalLineTo(7f)
        verticalLineTo(13f)
        close()
        moveTo(7f, 17f)
        horizontalLineTo(21f)
        verticalLineTo(15f)
        horizontalLineTo(7f)
        verticalLineTo(17f)
        close()
        moveTo(7f, 7f)
        verticalLineTo(9f)
        horizontalLineTo(21f)
        verticalLineTo(7f)
        horizontalLineTo(7f)
        close()
    }

    val Favorite: ImageVector = buildSvgIcon("Favorite") {
        moveTo(12f, 21.35f)
        lineTo(10.55f, 20.03f)
        curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
        curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
        curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f)
        curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
        curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
        curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
        lineTo(12f, 21.35f)
        close()
    }

    val FavoriteBorder: ImageVector = buildSvgIcon("FavoriteBorder") {
        moveTo(16.5f, 3f)
        curveTo(14.76f, 3f, 13.09f, 3.81f, 12f, 5.09f)
        curveTo(10.91f, 3.81f, 9.24f, 3f, 7.5f, 3f)
        curveTo(4.42f, 3f, 2f, 5.42f, 2f, 8.5f)
        curveTo(2f, 12.28f, 5.4f, 15.36f, 10.55f, 20.03f)
        lineTo(12f, 21.35f)
        lineTo(13.45f, 20.03f)
        curveTo(18.6f, 15.36f, 22f, 12.28f, 22f, 8.5f)
        curveTo(22f, 5.42f, 19.58f, 3f, 16.5f, 3f)
        close()
        moveTo(12.1f, 18.55f)
        lineTo(12f, 18.65f)
        lineTo(11.9f, 18.55f)
        curveTo(7.14f, 14.24f, 4f, 11.39f, 4f, 8.5f)
        curveTo(4f, 6.5f, 5.5f, 5f, 7.5f, 5f)
        curveTo(9.04f, 5f, 10.54f, 5.99f, 11.07f, 7.36f)
        horizontalLineTo(12.93f)
        curveTo(13.46f, 5.99f, 14.96f, 5f, 16.5f, 5f)
        curveTo(18.5f, 5f, 20f, 6.5f, 20f, 8.5f)
        curveTo(20f, 11.39f, 16.86f, 14.24f, 12.1f, 18.55f)
        close()
    }

    val Notifications: ImageVector = buildSvgIcon("Notifications") {
        moveTo(12f, 22f)
        curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f)
        horizontalLineTo(10f)
        curveTo(10f, 21.1f, 10.89f, 22f, 12f, 22f)
        close()
        moveTo(18f, 16f)
        verticalLineTo(11f)
        curveTo(18f, 7.93f, 16.36f, 5.36f, 13.5f, 4.68f)
        verticalLineTo(4f)
        curveTo(13.5f, 3.17f, 12.83f, 2.5f, 12f, 2.5f)
        curveTo(11.17f, 2.5f, 10.5f, 3.17f, 10.5f, 4f)
        verticalLineTo(4.68f)
        curveTo(7.63f, 5.36f, 6f, 7.92f, 6f, 11f)
        verticalLineTo(16f)
        lineTo(4f, 18f)
        verticalLineTo(19f)
        horizontalLineTo(20f)
        verticalLineTo(18f)
        lineTo(18f, 16f)
        close()
    }

    val Info: ImageVector = buildSvgIcon("Info") {
        moveTo(12f, 2f)
        curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
        close()
        moveTo(13f, 17f)
        horizontalLineTo(11f)
        verticalLineTo(11f)
        horizontalLineTo(13f)
        verticalLineTo(17f)
        close()
        moveTo(13f, 9f)
        horizontalLineTo(11f)
        verticalLineTo(7f)
        horizontalLineTo(13f)
        verticalLineTo(9f)
        close()
    }

    val Warning: ImageVector = buildSvgIcon("Warning") {
        moveTo(1f, 21f)
        horizontalLineTo(23f)
        lineTo(12f, 2f)
        lineTo(1f, 21f)
        close()
        moveTo(13f, 18f)
        horizontalLineTo(11f)
        verticalLineTo(16f)
        horizontalLineTo(13f)
        verticalLineTo(18f)
        close()
        moveTo(13f, 14f)
        horizontalLineTo(11f)
        verticalLineTo(10f)
        horizontalLineTo(13f)
        verticalLineTo(14f)
        close()
    }

    val Refresh: ImageVector = buildSvgIcon("Refresh") {
        moveTo(17.65f, 6.35f)
        curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
        curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
        curveTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f)
        curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
        horizontalLineTo(17.65f)
        curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
        curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
        curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
        curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
        lineTo(13f, 11f)
        horizontalLineTo(20f)
        verticalLineTo(4f)
        lineTo(17.65f, 6.35f)
        close()
    }

    val Share: ImageVector = buildSvgIcon("Share") {
        moveTo(18f, 16.08f)
        curveTo(17.24f, 16.08f, 16.56f, 16.38f, 16.04f, 16.85f)
        lineTo(8.91f, 12.7f)
        curveTo(8.96f, 12.47f, 9f, 12.24f, 9f, 12f)
        curveTo(9f, 11.76f, 8.96f, 11.53f, 8.91f, 11.3f)
        lineTo(15.96f, 7.19f)
        curveTo(16.5f, 7.69f, 17.21f, 8f, 18f, 8f)
        curveTo(19.66f, 8f, 21f, 6.66f, 21f, 5f)
        curveTo(21f, 3.34f, 19.66f, 2f, 18f, 2f)
        curveTo(16.34f, 2f, 15f, 3.34f, 15f, 5f)
        curveTo(15f, 5.24f, 15.04f, 5.47f, 15.09f, 5.7f)
        lineTo(8.04f, 9.81f)
        curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
        curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
        curveTo(3f, 13.66f, 4.34f, 15f, 6f, 15f)
        curveTo(6.79f, 15f, 7.5f, 14.69f, 8.04f, 14.19f)
        lineTo(15.16f, 18.34f)
        curveTo(15.11f, 18.55f, 15.08f, 18.77f, 15.08f, 19f)
        curveTo(15.08f, 20.61f, 16.39f, 21.92f, 18f, 21.92f)
        curveTo(19.61f, 21.92f, 20.92f, 20.61f, 20.92f, 19f)
        curveTo(20.92f, 17.39f, 19.61f, 16.08f, 18f, 16.08f)
        close()
    }

    val DateRange: ImageVector = buildSvgIcon("DateRange") {
        moveTo(9f, 11f)
        horizontalLineTo(7f)
        verticalLineTo(13f)
        horizontalLineTo(9f)
        verticalLineTo(11f)
        close()
        moveTo(13f, 11f)
        horizontalLineTo(11f)
        verticalLineTo(13f)
        horizontalLineTo(13f)
        verticalLineTo(11f)
        close()
        moveTo(17f, 11f)
        horizontalLineTo(15f)
        verticalLineTo(13f)
        horizontalLineTo(17f)
        verticalLineTo(11f)
        close()
        moveTo(19f, 4f)
        horizontalLineTo(18f)
        verticalLineTo(2f)
        horizontalLineTo(16f)
        verticalLineTo(4f)
        horizontalLineTo(8f)
        verticalLineTo(2f)
        horizontalLineTo(6f)
        verticalLineTo(4f)
        horizontalLineTo(5f)
        curveTo(3.89f, 4f, 3.01f, 4.9f, 3.01f, 6f)
        lineTo(3f, 20f)
        curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f)
        horizontalLineTo(19f)
        curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f)
        verticalLineTo(6f)
        curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f)
        close()
        moveTo(19f, 20f)
        horizontalLineTo(5f)
        verticalLineTo(9f)
        horizontalLineTo(19f)
        verticalLineTo(20f)
        close()
    }

    val PhotoCamera: ImageVector = buildSvgIcon("PhotoCamera") {
        moveTo(12f, 12f)
        curveTo(13.66f, 12f, 15f, 10.66f, 15f, 9f)
        curveTo(15f, 7.34f, 13.66f, 6f, 12f, 6f)
        curveTo(10.34f, 6f, 9f, 7.34f, 9f, 9f)
        curveTo(9f, 10.66f, 10.34f, 12f, 12f, 12f)
        close()
        moveTo(9f, 2f)
        lineTo(7.17f, 4f)
        horizontalLineTo(4f)
        curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
        verticalLineTo(18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
        horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
        verticalLineTo(6f)
        curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
        horizontalLineTo(16.83f)
        lineTo(15f, 2f)
        horizontalLineTo(9f)
        close()
    }

    val Settings: ImageVector = Build
    val Package: ImageVector = ShoppingCart

    val Verified: ImageVector = CheckCircle
    val Published: ImageVector = ViewModule

    val ContentCopy: ImageVector = buildSvgIcon("ContentCopy") {
        moveTo(16f, 1f)
        horizontalLineTo(4f)
        curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
        verticalLineTo(17f)
        horizontalLineTo(4f)
        verticalLineTo(3f)
        horizontalLineTo(16f)
        verticalLineTo(1f)
        close()
        moveTo(19f, 5f)
        horizontalLineTo(8f)
        curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
        verticalLineTo(21f)
        curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
        horizontalLineTo(19f)
        curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
        verticalLineTo(7f)
        curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
        close()
    }

    val ThumbUp: ImageVector = buildSvgIcon("ThumbUp") {
        moveTo(1f, 21f)
        horizontalLineTo(5f)
        verticalLineTo(9f)
        horizontalLineTo(1f)
        verticalLineTo(21f)
        close()
        moveTo(23f, 10f)
        curveTo(23f, 8.9f, 22.1f, 8f, 21f, 8f)
        horizontalLineTo(14.69f)
        lineTo(15.64f, 3.43f)
        lineTo(15.67f, 3.11f)
        curveTo(15.67f, 2.7f, 15.5f, 2.32f, 15.23f, 2.05f)
        lineTo(14.17f, 1f)
        lineTo(7.59f, 7.59f)
        curveTo(7.22f, 7.95f, 7f, 8.45f, 7f, 9f)
        verticalLineTo(19f)
        curveTo(7f, 20.1f, 7.9f, 21f, 9f, 21f)
        horizontalLineTo(18f)
        curveTo(18.83f, 21f, 19.54f, 20.5f, 19.84f, 19.78f)
        lineTo(22.86f, 12.73f)
        curveTo(22.95f, 12.5f, 23f, 12.26f, 23f, 12f)
        verticalLineTo(10f)
        close()
    }

    val Bookmark: ImageVector = buildSvgIcon("Bookmark") {
        moveTo(17f, 3f)
        horizontalLineTo(7f)
        curveTo(5.9f, 3f, 5.01f, 3.9f, 5.01f, 5f)
        lineTo(5f, 21f)
        lineTo(12f, 18f)
        lineTo(19f, 21f)
        lineTo(19f, 5f)
        curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
        close()
    }

    val BookmarkBorder: ImageVector = buildSvgIcon("BookmarkBorder") {
        moveTo(17f, 3f)
        horizontalLineTo(7f)
        curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
        verticalLineTo(21f)
        lineTo(12f, 18f)
        lineTo(19f, 21f)
        verticalLineTo(5f)
        curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
        close()
        moveTo(17f, 18f)
        lineTo(12f, 15.82f)
        lineTo(7f, 18f)
        verticalLineTo(5f)
        horizontalLineTo(17f)
        verticalLineTo(18f)
        close()
    }

    fun getVectorForCategoryOrEmoji(iconStr: String?, categoryType: String = "PRODUCT"): ImageVector {
        val str = iconStr?.lowercase() ?: ""
        return when {
            str.contains("car") || str.contains("garage") || str.contains("wash") || str.contains("🚗") -> Work
            str.contains("phone") || str.contains("charger") || str.contains("mobile") || str.contains("📱") || str.contains("🔌") -> Phone
            str.contains("service") || str.contains("repair") || str.contains("gear") || str.contains("⚙") || str.contains("🔧") -> Build
            str.contains("food") || str.contains("rice") || str.contains("spoon") || str.contains("restaurant") || str.contains("🍚") || str.contains("🥄") || str.contains("🍔") -> ShoppingCart
            str.contains("job") || str.contains("work") || str.contains("briefcase") || str.contains("💼") -> Work
            str.contains("offer") || str.contains("promo") || str.contains("discount") || str.contains("tag") || str.contains("🏷") || str.contains("🎁") -> LocalOffer
            str.contains("shop") || str.contains("store") || str.contains("business") || str.contains("🏢") || str.contains("🏪") -> Storefront
            str.contains("cart") || str.contains("checkout") || str.contains("🛒") -> ShoppingCart
            str.contains("deliver") || str.contains("truck") || str.contains("🚚") -> ShoppingCart
            str.contains("location") || str.contains("pin") || str.contains("map") || str.contains("📍") || str.contains("🗺") -> LocationOn
            str.contains("user") || str.contains("profile") || str.contains("person") || str.contains("👤") -> Person
            categoryType.equals("SERVICE", ignoreCase = true) -> Build
            categoryType.equals("BUSINESS", ignoreCase = true) -> Storefront
            else -> ShoppingCart
        }
    }

    // Minimalist outline category icons (Lucide-style, strokeWidth = 1.75)
    val CatLaptop: ImageVector = buildOutlineSvgIcon(
        "CatLaptop",
        "M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9",
        "M2 16h20v1a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2z"
    )
    val CatSmartphone: ImageVector = buildOutlineSvgIcon(
        "CatSmartphone",
        "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z",
        "M12 18h0.01"
    )
    val CatShirt: ImageVector = buildOutlineSvgIcon(
        "CatShirt",
        "M20.38 3.46L16 2a4 4 0 0 1-8 0L3.62 3.46a2 2 0 0 0-1.34 2.23l0.58 3.47a1 1 0 0 0 0.99 0.84H6v10c0 1.1 0.9 2 2 2h8a2 2 0 0 0 2-2V10h2.15a1 1 0 0 0 0.99-0.84l0.58-3.47a2 2 0 0 0-1.34-2.23z"
    )
    val CatHome: ImageVector = buildOutlineSvgIcon(
        "CatHome",
        "M3 10.5L12 3l9 7.5",
        "M5 9.5V20a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5",
        "M9 21v-6a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v6"
    )
    val CatShoppingBasket: ImageVector = buildOutlineSvgIcon(
        "CatShoppingBasket",
        "M5 11l4-7",
        "M19 11l-4-7",
        "M2 11h20",
        "M3.5 11l1.6 7.4A2 2 0 0 0 7 20h10a2 2 0 0 0 2-1.6l1.5-7.4",
        "M9 11v5",
        "M12 11v5",
        "M15 11v5"
    )
    val CatSparkles: ImageVector = buildOutlineSvgIcon(
        "CatSparkles",
        "M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9L12 3z",
        "M19 15l0.7 1.8L21.5 17.5l-1.8 0.7L19 20l-0.7-1.8-1.8-0.7 1.8-0.7L19 15z",
        "M5 4l0.5 1.3L6.8 5.8 5.5 6.3 5 7.6 4.5 6.3 3.2 5.8l1.3-0.5L5 4z"
    )
    val CatHammer: ImageVector = buildOutlineSvgIcon(
        "CatHammer",
        "M15 12l-8.5 8.5c-0.83 0.83-2.17 0.83-3 0a2.12 2.12 0 0 1 0-3L12 9",
        "M17.64 15L22 10.64",
        "M20.91 11.7l-1.25-1.25c-0.6-0.6-0.93-1.4-0.93-2.25v-0.86L16.01 4.6a5.56 5.56 0 0 0-3.94-1.64H9l0.92 0.82A6.18 6.18 0 0 1 12 8.4v1.56l2 2h2.47l2.26 1.91"
    )
    val CatCar: ImageVector = buildOutlineSvgIcon(
        "CatCar",
        "M19 17h2c0.6 0 1-0.4 1-1v-3c0-0.9-0.7-1.7-1.5-1.9L18 10l-2.3-4.6A2 2 0 0 0 13.9 4H10.1a2 2 0 0 0-1.8 1.4L6 10l-2.5 1.1C2.7 11.3 2 12.1 2 13v3c0 0.6 0.4 1 1 1h2",
        "M9 17a2 2 0 1 1-4 0a2 2 0 0 1 4 0z",
        "M9 17h6",
        "M19 17a2 2 0 1 1-4 0a2 2 0 0 1 4 0z"
    )
    val CatLandmark: ImageVector = buildOutlineSvgIcon(
        "CatLandmark",
        "M3 22h18",
        "M6 18v-7",
        "M10 18v-7",
        "M14 18v-7",
        "M18 18v-7",
        "M12 2L20 7H4L12 2z"
    )
    val CatWrench: ImageVector = buildOutlineSvgIcon(
        "CatWrench",
        "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"
    )
    val CatScissors: ImageVector = buildOutlineSvgIcon(
        "CatScissors",
        "M9 6a3 3 0 1 1-6 0a3 3 0 0 1 6 0z",
        "M9 18a3 3 0 1 1-6 0a3 3 0 0 1 6 0z",
        "M20 4L8.12 15.88",
        "M14.47 14.48L20 20",
        "M8.12 8.12L12 12"
    )
    val CatCpu: ImageVector = buildOutlineSvgIcon(
        "CatCpu",
        "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
        "M9 9h6v6H9z",
        "M9 1v3",
        "M15 1v3",
        "M9 20v3",
        "M15 20v3",
        "M20 9h3",
        "M20 14h3",
        "M1 9h3",
        "M1 14h3"
    )
    val CatTruck: ImageVector = buildOutlineSvgIcon(
        "CatTruck",
        "M1 3h15v13H1z",
        "M16 8h4l3 3v5h-7V8z",
        "M8 18.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 0 1 5 0z",
        "M21 18.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 0 1 5 0z"
    )
    val CatDroplets: ImageVector = buildOutlineSvgIcon(
        "CatDroplets",
        "M7 16.3c2.2 0 4-1.83 4-4.05 0-1.16-0.57-2.26-1.71-3.19C8.15 8.12 7.29 6.75 7 5.3c-0.29 1.45-1.14 2.84-2.29 3.76C3.57 9.99 3 11.1 3 12.25c0 2.22 1.8 4.05 4 4.05z",
        "M12.56 6.6A10.97 10.97 0 0 0 14 3.02c0.5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a6.98 6.98 0 0 1-11.91 4.97"
    )
    val CatPrinter: ImageVector = buildOutlineSvgIcon(
        "CatPrinter",
        "M6 9V2h12v7",
        "M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2",
        "M6 14h12v8H6z"
    )
    val CatHeartPulse: ImageVector = buildOutlineSvgIcon(
        "CatHeartPulse",
        "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 0.5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7z",
        "M3.22 12H9.5l0.5-1 2 4.5 2-7 1.5 3.5h5.27"
    )
    val CatFurniture: ImageVector = buildOutlineSvgIcon(
        "CatFurniture",
        "M4 11V7a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v4",
        "M2 13a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v4H2z",
        "M4 17v3",
        "M20 17v3"
    )
    val CatStationery: ImageVector = buildOutlineSvgIcon(
        "CatStationery",
        "M4 19.5A2.5 2.5 0 0 1 6.5 17H20",
        "M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z",
        "M8 7h8",
        "M8 11h6"
    )
    val CatFundi: ImageVector = buildOutlineSvgIcon(
        "CatFundi",
        "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z",
        "M3 3l5 5"
    )
    val CatEducation: ImageVector = buildOutlineSvgIcon(
        "CatEducation",
        "M22 10l-10-5L2 10l10 5 10-5z",
        "M6 12v5c3 3 9 3 12 0v-5",
        "M22 10v6"
    )
    val CatAgriculture: ImageVector = buildOutlineSvgIcon(
        "CatAgriculture",
        "M12 22V12",
        "M12 12C12 7 7 3 2 3c0 5 4 9 10 9z",
        "M12 15c0-4 4-8 10-8-1 5-4 8-10 8z"
    )
    val CatSports: ImageVector = buildOutlineSvgIcon(
        "CatSports",
        "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
        "M12 6l4 3-1.5 4.5h-5L8 9l4-3z",
        "M12 2v4",
        "M16 9l5.5-1.5",
        "M14.5 13.5l3.5 5",
        "M9.5 13.5l-3.5 5",
        "M8 9L2.5 7.5"
    )
    val CatCatering: ImageVector = buildOutlineSvgIcon(
        "CatCatering",
        "M3 2v7c0 1.1 0.9 2 2 2h4a2 2 0 0 0 2-2V2",
        "M7 2v20",
        "M21 15V2a5 5 0 0 0-5 5v6c0 1.1 0.9 2 2 2h3v7"
    )
    val CatEvents: ImageVector = buildOutlineSvgIcon(
        "CatEvents",
        "M9 18V5l12-2v13",
        "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
        "M21 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"
    )
    val CatBeaches: ImageVector = buildOutlineSvgIcon(
        "CatBeaches",
        "M2 18c2-2 4-2 6 0s4 2 6 0 4-2 6 0",
        "M2 14c2-2 4-2 6 0s4 2 6 0 4-2 6 0",
        "M12 10V3",
        "M7 8a5 5 0 0 1 10 0"
    )
    val CatWorship: ImageVector = buildOutlineSvgIcon(
        "CatWorship",
        "M12 2v5",
        "M9 5h6",
        "M5 22V10l7-4 7 4v12",
        "M9 22v-5a3 3 0 0 1 6 0v5"
    )
    val CatGovernment: ImageVector = buildOutlineSvgIcon(
        "CatGovernment",
        "M3 22h18",
        "M5 22V10",
        "M9 22V10",
        "M15 22V10",
        "M19 22V10",
        "M2 10l10-7 10 7H2z"
    )
    val CatMarkets: ImageVector = buildOutlineSvgIcon(
        "CatMarkets",
        "M3 9l2-5h14l2 5",
        "M3 9a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0",
        "M5 12v9h14v-9",
        "M9 21v-5h6v5"
    )

    fun categoryIcon(categoryId: String): ImageVector = when (categoryId.lowercase()) {
        "electronics" -> CatLaptop
        "phones" -> CatSmartphone
        "fashion" -> CatShirt
        "home" -> CatHome
        "furniture" -> CatFurniture
        "food" -> CatShoppingBasket
        "beauty" -> CatSparkles
        "hardware" -> CatHammer
        "auto" -> CatCar
        "agriculture" -> CatAgriculture
        "stationery" -> CatStationery
        "sports" -> CatSports
        "financial" -> CatLandmark
        "garage" -> CatWrench
        "salon" -> CatScissors
        "repair" -> CatCpu
        "delivery" -> CatTruck
        "homelaundry" -> CatDroplets
        "printing" -> CatPrinter
        "catering" -> CatCatering
        "events" -> CatEvents
        "health" -> CatHeartPulse
        "fundi" -> CatFundi
        "education" -> CatEducation
        "beaches" -> CatBeaches
        "schools" -> CatEducation
        "worship" -> CatWorship
        "government" -> CatGovernment
        "markets" -> CatMarkets
        else -> ShoppingBag
    }

    // Clean outline UI icons (Lucide-style, strokeWidth = 1.75) for Job Details, Filters & Location Picker
    val Layers: ImageVector = buildOutlineSvgIcon(
        "Layers",
        "M12 2L2 7l10 5 10-5-10-5z",
        "M2 17l10 5 10-5",
        "M2 12l10 5 10-5"
    )

    val MapPin: ImageVector = buildOutlineSvgIcon(
        "MapPin",
        "M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z",
        "M15 10a3 3 0 1 1-6 0a3 3 0 0 1 6 0z"
    )

    val Calendar: ImageVector = buildOutlineSvgIcon(
        "Calendar",
        "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
        "M16 2v4",
        "M8 2v4",
        "M3 10h18"
    )

    val MapOutline: ImageVector = buildOutlineSvgIcon(
        "MapOutline",
        "M1 6v16l7-4 8 4 7-4V2l-7 4-8-4-7 4z",
        "M8 2v16",
        "M16 6v16"
    )

    val ZapOutline: ImageVector = buildOutlineSvgIcon(
        "ZapOutline",
        "M13 2L3 14h9l-1 8 10-12h-9l1-8z"
    )

    val SlidersOutline: ImageVector = buildOutlineSvgIcon(
        "SlidersOutline",
        "M4 6h16",
        "M7 12h10",
        "M10 18h4"
    )

    val PhoneOutline: ImageVector = buildOutlineSvgIcon(
        "PhoneOutline",
        "M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 0.7 2.81 2 2 0 0 1-0.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-0.45 12.84 12.84 0 0 0 2.81 0.7A2 2 0 0 1 22 16.92z"
    )

    val WhatsAppOutline: ImageVector = buildOutlineSvgIcon(
        "WhatsAppOutline",
        "M21 11.5a8.38 8.38 0 0 1-0.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-0.9L3 21l1.9-5.7a8.38 8.38 0 0 1-0.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-0.9h0.5a8.48 8.48 0 0 1 8 8v0.5z"
    )

    val PaperclipOutline: ImageVector = buildOutlineSvgIcon(
        "PaperclipOutline",
        "M21.44 11.05l-9.19 9.19a6 6 0 0 1-8.49-8.49l9.19-9.19a4 4 0 0 1 5.66 5.66l-9.2 9.19a2 2 0 0 1-2.83-2.83l8.49-8.48"
    )

    val ClockOutline: ImageVector = buildOutlineSvgIcon(
        "ClockOutline",
        "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
        "M12 6v6l4 2"
    )

    val SmartphoneOutline: ImageVector = buildOutlineSvgIcon(
        "SmartphoneOutline",
        "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z",
        "M12 18h0.01"
    )

    val DesktopOutline: ImageVector = buildOutlineSvgIcon(
        "DesktopOutline",
        "M2 3h20a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H2a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z",
        "M8 21h8",
        "M12 17v4"
    )

    /**
     * Official 4-color Google 'G' mark. Render with Image(...) rather than Icon(...) to preserve brand colors.
     */
    val GoogleG: ImageVector by lazy {
        ImageVector.Builder(
            name = "GoogleG",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes("M22.56 12.25c0-0.78-0.07-1.53-0.2-2.25H12v4.26h5.92c-0.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"),
                fill = SolidColor(Color(0xFF4285F4))
            )
            addPath(
                pathData = addPathNodes("M12 23c2.97 0 5.46-0.98 7.28-2.66l-3.57-2.77c-0.98 0.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"),
                fill = SolidColor(Color(0xFF34A853))
            )
            addPath(
                pathData = addPathNodes("M5.84 14.09c-0.22-0.66-0.35-1.36-0.35-2.09s0.13-1.43 0.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s0.43 3.45 1.18 4.93l2.85-2.22 0.81-0.62z"),
                fill = SolidColor(Color(0xFFFBBC05))
            )
            addPath(
                pathData = addPathNodes("M12 5.38c1.62 0 3.06 0.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c0.87-2.6 3.3-4.53 6.16-4.53z"),
                fill = SolidColor(Color(0xFFEA4335))
            )
        }.build()
    }
}
