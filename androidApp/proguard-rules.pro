# Regras do R8 / ProGuard para builds de release do Mashle.
# Mantém apenas o estritamente necessário para serialização de rotas, SQLCipher,
# AndroidX Credential Manager (Google Sign-In) e rastreio seguro.

# Mantém números de linha nos rastreamentos de erro sem expor nomes de variáveis locais
-keepattributes SourceFile,LineNumberTable

# Mantém as classes @Serializable de rotas do Navigation Compose e modelos locais após ofuscação R8
-keepclassmembers class com.mashle.app.ui.navigation.** {
    *** Companion;
    *** serializer();
}
-keep class com.mashle.app.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.mashle.app.domain.model.ProgressPhoto {
    *** Companion;
    *** serializer();
}
-keep class com.mashle.app.domain.model.ProgressPhoto$$serializer { *; }

# Mantém as classes JNI nativas do SQLCipher para Android
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# AndroidX Credential Manager + Google ID (Login com Google em builds R8)
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# AndroidX Health Connect (leitura opcional de peso em balancas inteligentes)
-dontwarn androidx.health.connect.**
