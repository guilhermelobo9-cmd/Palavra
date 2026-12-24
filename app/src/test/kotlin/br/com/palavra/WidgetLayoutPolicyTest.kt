package br.com.palavra

import br.com.palavra.widget.WidgetLayoutPolicy
import org.junit.Test

class WidgetLayoutPolicyTest {
    @Test fun smallAndLargeFontsUseFullReview() {
        check(WidgetLayoutPolicy.fullReviewOnly(180f, 140f, 1f, false))
        check(WidgetLayoutPolicy.fullReviewOnly(320f, 400f, 1.5f, false))
    }
    @Test fun revealHasMoreRoomReserved() {
        check(!WidgetLayoutPolicy.fullReviewOnly(250f, 240f, 1f, false))
        check(WidgetLayoutPolicy.fullReviewOnly(250f, 240f, 1f, true))
        check(!WidgetLayoutPolicy.fullReviewOnly(320f, 340f, 1f, true))
    }
    @Test fun largeArtOnlyWhenRoom() {
        check(!WidgetLayoutPolicy.largeArt(180f, 140f))
        check(!WidgetLayoutPolicy.largeArt(320f, 200f))
        check(WidgetLayoutPolicy.largeArt(250f, 240f))
    }
    @Test fun exposureLogoFitsHostAndRespectsPreferences() {
        check(WidgetLayoutPolicy.exposureLogoHeight(180f, 260f, 1f, true) == 0)
        check(WidgetLayoutPolicy.exposureLogoHeight(300f, 140f, 1f, true) == 0)
        check(WidgetLayoutPolicy.exposureLogoHeight(300f, 300f, 1.5f, true) == 0)
        check(WidgetLayoutPolicy.exposureLogoHeight(300f, 300f, 1f, false) == 0)
        check(WidgetLayoutPolicy.exposureLogoHeight(250f, 190f, 1f, true) == 42)
        check(WidgetLayoutPolicy.exposureLogoHeight(250f, 225f, 1f, true) == 52)
        check(WidgetLayoutPolicy.exposureLogoHeight(300f, 260f, 1f, true) == 68)
        check(WidgetLayoutPolicy.HORIZONTAL_LOGO_ASPECT > 2f)
    }
    @Test fun exposureActionsFitCompactAndRoomyHosts() {
        check(WidgetLayoutPolicy.exposureActionHeight(true) == 36)
        check(WidgetLayoutPolicy.exposureActionHeight(false) == 42)
        check(!WidgetLayoutPolicy.exposureShowExample(225f, false))
        check(WidgetLayoutPolicy.exposureShowExample(260f, false))
        check(!WidgetLayoutPolicy.exposureShowExample(300f, true))
    }
    @Test fun contextLengthRespectsLayout() {
        check(WidgetLayoutPolicy.contextLines(320f, true) == 1)
        check(WidgetLayoutPolicy.contextLines(390f, true) == 3)
        check(WidgetLayoutPolicy.contextLines(240f, false) == 1)
    }
}
