package com.stalemated.lib.client;

//? if <1.21.4 {
import java.util.Arrays;

final class GeoItems {
    private static final String GECKOLIB_AND_AZURELIB_TYPE = "GeoAnimatable";

    private GeoItems() {}

    static boolean isGeo(Class<?> type) {
        if (type == null) return false;
        if (type.getSimpleName().equals(GECKOLIB_AND_AZURELIB_TYPE)) return true;
        return isGeo(type.getSuperclass()) || Arrays.stream(type.getInterfaces()).anyMatch(GeoItems::isGeo);
    }
}
//?}
