package com.example.myapp.security;

/** Kunci atribut sesi untuk mod sokongan (log masuk sebagai pengguna lain). */
public final class SokonganSession {
    private SokonganSession() {}
    public static final String ATTR_ASAL = "SOKONGAN_ASAL";            // Authentication pentadbir asal
    public static final String ATTR_PERANAN_ASAL = "SOKONGAN_PERANAN_ASAL";
    public static final String ATTR_TARGET = "SOKONGAN_TARGET";        // no. pengenalan pengguna disokong
    public static final String ATTR_SEBAB = "SOKONGAN_SEBAB";
}
