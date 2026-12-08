# Mashle

Aplicativo moderno, **offline-first** e privado para acompanhamento de **peso, medidas corporais, conquistas e amigos**, desenvolvido do zero em **Kotlin Multiplatform (KMP) + Compose Multiplatform**.

> **Privacidade por padrão:** seus registros de saúde ficam criptografados localmente (**SQLCipher + Android Keystore**) e sincronizados de forma privada na sua conta **Firebase**. No perfil social, você escolhe exatamente o que mostrar aos amigos (peso exato e variação vêm desligados por padrão e nem são enviados ao perfil público quando desativados).

---

## Funcionalidades (v2.0)

- **Identidade visual moderna:** tema Claro e Escuro alinhados à logo oficial (`#293237` + `#7CE7AA`), cartões hero com gradiente, botões animados com spring, transições suaves e gráfico Bézier animado.
- **Conta segura (Firebase Auth):** login obrigatório com **E-mail/Senha** ou **Google** (via AndroidX Credential Manager), recuperação de senha e exclusão completa da conta (Firebase Auth + Nuvem + Local).
- **Sincronização automática (Cloud Firestore):** backup privado offline-first em tempo real ao salvar/editar/excluir registros e ao retornar ao app.
- **Onboarding e Dashboard:** IMC com classificação, barra animada de progresso até a meta e gráfico Bézier em **Canvas** (`7 dias`, `30 dias`, `3 meses` e `tudo`).
- **Peso e Medidas Corporais:** registro rápido com data/hora e nota opcional, além de cintura, quadril, peito, braço, coxa e pescoço.
- **Histórico:** filtros por tipo, edição e exclusão com confirmação.
- **Perfil Social e Conquistas:** `@usuario` único, bio, cor de avatar, 12 medalhas automáticas, contador de sequência (streak) e 5 controles granulares de privacidade.
- **Amigos e Feed:** busca por `@usuario`, convites (enviar, aceitar, recusar, cancelar, remover) e reações animadas (`👏`, `🔥`, `💪`) nas conquistas dos amigos.
- **Segurança nativa:** bloqueio por biometria/PIN (`BiometricPrompt`) + proteção da tela de recentes (`FLAG_SECURE`).

---

## Stack e Arquitetura

Toda a interface e a lógica principal vivem no módulo compartilhado (`composeApp/src/commonMain`), com estrutura pronta para receber iOS no futuro usando `expect/actual` apenas quando necessário.

| Camada / Recurso | Tecnologia |
| :--- | :--- |
| **Linguagem & UI** | Kotlin Multiplatform `2.4.21` + Compose Multiplatform `1.12.2` + Material 3 `1.9.0` |
| **Arquitetura** | MVVM com camadas separadas (`ui`, `domain`, `data`) e repositórios por interface |
| **Navegação** | Navigation Compose Multiplatform `2.10.0` |
| **Injeção de dependências** | Koin `4.2.2` |
| **Banco local criptografado** | SQLDelight `2.4.1` + SQLCipher for Android `4.21.0` + Android Keystore |
| **Autenticação & Nuvem** | Firebase BoM `35.2.0` (Auth + Cloud Firestore Spark) + AndroidX Credential Manager `1.6.0` |
| **Datas e preferências** | `kotlinx-datetime` `0.8.0` + `multiplatform-settings` `1.3.0` |
| **Gráfico de evolução** | Canvas nativo do Compose com curva Bézier animada *(zero dependência externa)* |

---

## Segurança

- **Banco local criptografado:** SQLCipher com chave gerada e guardada no **Android Keystore** (`android:allowBackup="false"`).
- **Regras rigorosas no Firestore (`firestore.rules`):** dados privados estritamente *owner-only*, perfis públicos com validação de privacidade no servidor, amizades restritas aos participantes e negação padrão (*default deny*).
- **Bloqueio nativo:** `BiometricPrompt` usando biometria/PIN do aparelho + `FLAG_SECURE`.
- **Exclusão completa (LGPD / Google Play):** opção dedicada para apagar todos os dados ou excluir permanentemente a conta (Auth + Firestore + banco local).
- **Release protegido:** ofuscação e redução de código com **R8** habilitados nos builds de `release`.

---

## Como Rodar e Testar

### 1. Pelo Android Studio
1. Abra a pasta do projeto no **Android Studio**.
2. Confirme em `Settings > Build, Execution, Deployment > Build Tools > Gradle` que o **Gradle JDK** está apontando para o JDK embutido (`jbr-25` ou Java 21+).
3. Selecione a configuração **`androidApp`**, escolha seu emulador ou celular e clique em **Run**.

### 2. Pelo Terminal (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :composeApp:testAndroidHostTest :androidApp:assembleDebug :androidApp:assembleRelease
```

---

## Progresso do Projeto

### MVP v1.0
- [x] **Etapas 0–11:** Projeto KMP, Material 3, SQLDelight, Onboarding, Peso, Medidas, Dashboard/IMC/Gráfico, Histórico, Configurações, SQLCipher + Keystore, Biometria + `FLAG_SECURE`, testes e R8.

### Evolução v2.0 — Conta Firebase, Perfil Social, Amigos, Conquistas e Identidade Visual
- [x] **Etapa 12:** Firebase Auth (E-mail/Senha e Google via Credential Manager) com login obrigatório
- [x] **Etapa 13:** Sincronização segura na nuvem (Firestore privado + offline-first + `firestore.rules`)
- [x] **Etapa 14:** Logo oficial nos ícones + tela de login estilizada + sincronização automática + Perfil social (`@usuario`), privacidade configurável e Conquistas
- [x] **Etapa 15:** Amigos (busca por `@usuario`, convites, aceitar/recusar, remover) e Feed de Conquistas com reações (`👏` `🔥` `💪`)
- [x] **Etapa 16:** Auditoria final de `firestore.rules`, exclusão completa da conta (Auth + Nuvem + Local), renovação visual completa com botões modernos e animações, testes finais e build Release R8

### Evolução v3.0 — Gráficos Interativos, Inteligência Corporal, Engajamento e Widget
- [x] **Etapa 17:** Gráfico interativo com toque/arraste (tooltip), linha de tendência (média móvel 7 dias) e gráfico de evolução de medidas corporais
- [x] **Etapa 18:** Estimativa de % de gordura corporal (US Navy), resumo mensal e exportação de relatório CSV/PDF
- [x] **Etapa 19:** Animação de confete e haptics, badges de convites/reações e lembretes locais configuráveis
- [x] **Etapa 20:** Cartão compartilhável de conquistas (WhatsApp/Stories) e ranking de constância entre amigos
- [x] **Etapa 21:** Widget Android na tela inicial + preparação para Google Play Store (Política de Privacidade e `.aab`)

### Evolução v4.0 — Inteligência Avançada, Hábitos, Fotos Privadas e Health Connect
- [x] **Etapa 22:** Ritmo semanal e previsão da meta, comparativo "Dia 1 vs. Agora" e Modo Discreto (`👁️`)
- [x] **Etapa 23:** Tags rápidas no registro de peso, mini-tracker de hidratação (água) e Splash Screen oficial Android 12+
- [x] **Etapa 24:** Edição completa do perfil físico e importação de backup CSV
- [x] **Etapa 25:** Fotos de progresso 100% locais e privadas com comparador Antes × Depois (slider)
- [x] **Etapa 26:** Integração Android Health Connect (balanças inteligentes) e validação final v4.0

### Evolução v5.0 — Inteligência Corporal, Constância, Produtividade e Polimento Final
- [x] **Etapa 27:** Calculadora de TMB/TDEE e proteína diária + detector de platô e insights inteligentes
- [x] **Etapa 28:** Mini check-in de treino, mapa de calor mensal de constância e desafios
- [x] **Etapa 29:** Atalhos nativos do ícone (App Shortcuts) e lembrete inteligente com botão de teste
- [x] **Etapa 30:** Health Connect em mão dupla (escrita opcional de peso)
- [x] **Etapa 31:** Acessibilidade, seção "Sobre o Mashle" com Política de Privacidade no app e validação final v5.0 (R8 + AAB)

---

## Publicando na Google Play Store (Guia Rápido)

1. **Política de Privacidade:** já pronta em [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md). Você pode publicá-la gratuitamente ativando o **GitHub Pages** nas configurações do repositório (`Settings > Pages > Branch: main`).
2. **Gerar sua chave de assinatura de produção (`.jks`) — apenas uma vez e guardar em local seguro (NUNCA subir no Git!):**
   ```powershell
   keytool -genkeypair -v -keystore mashle-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mashle
   ```
3. **Criar o arquivo `keystore.properties` na raiz do projeto** (já protegido no `.gitignore`):
   ```properties
   storeFile=mashle-release.jks
   storePassword=SUA_SENHA_AQUI
   keyAlias=mashle
   keyPassword=SUA_SENHA_AQUI
   ```
4. **Registrar o SHA-1 / SHA-256 de produção no Firebase Console** (e o SHA-1 do *App Signing* da Google Play após o primeiro envio) para que o Login com Google funcione também na loja.
5. **Gerar o Android App Bundle (`.aab`) assinado e ofuscado com R8:**
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat :androidApp:bundleRelease
   ```
   O arquivo final ficará em `androidApp/build/outputs/bundle/release/androidApp-release.aab`, pronto para enviar no **Google Play Console**.
