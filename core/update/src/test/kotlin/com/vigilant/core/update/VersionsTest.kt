package com.vigilant.core.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class VersionsTest {
    @Test fun comparesNumerically() {
        assertThat(Versions.isNewer("v1.10.0", "1.9.3")).isTrue()
        assertThat(Versions.isNewer("1.2.0", "1.2.0")).isFalse()
        assertThat(Versions.isNewer("1.2", "1.2.1")).isFalse()
        assertThat(Versions.isNewer("2.0.0-beta", "1.9.9")).isTrue()
        assertThat(Versions.isNewer("1.1.0", "1.2.0")).isFalse()
    }
}
