package com.penagaya

import com.penagaya.util.PusakaLaunch
import com.penagaya.util.PusakaLaunch.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class PusakaLaunchTest {
    @Test fun halamanLoginDitunggu() = assertEquals(Step.WAIT, PusakaLaunch.stepFor("https://pusaka-v3.kemenag.go.id/login"))
    @Test fun sudahDiPresensi() = assertEquals(Step.DONE, PusakaLaunch.stepFor("https://pusaka-v3.kemenag.go.id/profile/presence"))
    @Test fun setelahMasukPindahKePresensi() = assertEquals(Step.GO, PusakaLaunch.stepFor("https://pusaka-v3.kemenag.go.id/dashboard"))
    @Test fun situsLainTidakDisentuh() = assertEquals(Step.WAIT, PusakaLaunch.stepFor("https://sso.kemenag.go.id/auth/signin"))
}
