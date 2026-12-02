# Mashle

Aplicativo **local-first** (100% offline, simples, bonito e seguro) para controle de **peso e medidas corporais**, desenvolvido do zero em **Kotlin Multiplatform (KMP) + Compose Multiplatform**.

> **Privacidade em primeiro lugar:** todos os seus dados ficam apenas no seu aparelho. O aplicativo não usa internet, não exige login, não possui anúncios nem rastreamento (analytics).

---

## Funcionalidades do MVP

- **Onboarding:** cadastro inicial de nome, data de nascimento, sexo, altura, meta de peso e unidades (`kg/lb`, `cm/in`).
- **Registro de peso:** lançamento rápido com data/hora e nota opcional.
- **Registro de medidas corporais:** cintura, quadril, peito, braço, coxa e pescoço.
- **Tela inicial (Dashboard):** peso atual, cálculo e faixa de IMC, progresso até a meta e gráfico de evolução desenhado com **Canvas do Compose** (filtros: `7 dias`, `30 dias`, `3 meses` e `tudo`).
- **Histórico:** visualização cronológica de registros com opção de editar e excluir.
- **Configurações:** troca de unidades, tema claro/escuro, edição de meta e opção para apagar todos os dados.
- **Bloqueio de segurança:** proteção por biometria/PIN nativo do Android (`BiometricPrompt`) ao retornar para o app.

*Fora do escopo do MVP:* fotos, nuvem/login, exportação, lembretes, widgets e integração com apps de saúde.

---

## Stack e Arquitetura

Toda a interface e a lógica principal vivem no módulo compartilhado (`composeApp/src/commonMain`), com estrutura pronta para receber iOS no futuro usando `expect/actual` apenas quando necessário.

| Camada / Recurso | Tecnologia |
| :--- | :--- |
| **Linguagem & UI** | Kotlin Multiplatform `2.4.21` + Compose Multiplatform `1.12.2` + Material 3 `1.9.0` |
| **Arquitetura** | MVVM com camadas separadas (`ui`, `domain`, `data`) e repositórios por interface |
| **Navegação** | Navigation Compose Multiplatform `2.10.0` |
| **Injeção de dependências** | Koin `4.2.2` |
| **Banco de dados local** | SQLDelight `2.4.1` |
| **Criptografia (Android)** | SQLCipher for Android `4.21.0` + Android Keystore |
| **Datas e preferências** | `kotlinx-datetime` `0.8.0` + `multiplatform-settings` `1.3.0` *(apenas dados não sensíveis)* |
| **Gráfico de evolução** | Canvas nativo do Compose *(zero dependência externa pesada)* |

---

## Segurança

- **Sem internet:** nenhuma permissão de rede no `AndroidManifest.xml`.
- **Sem backup automático:** `android:allowBackup="false"` + regras explícitas para Android 11 e Android 12+.
- **Banco criptografado:** SQLCipher com chave gerada e guardada no **Android Keystore** (nenhuma chave no código).
- **Bloqueio nativo:** `BiometricPrompt` usando a biometria/PIN do próprio aparelho.
- **Release protegido:** ofuscação e redução de código com **R8** habilitados nos builds de `release`.
- **Validação rigorosa:** proteção contra campos vazios, valores absurdos e diferença entre vírgula e ponto, sem expor dados pessoais em logs.

---

## Estrutura de Pastas

```text
Mashle/
├── androidApp/                 # Módulo Android (porta de entrada, Manifest, R8 e geração do APK)
├── composeApp/                 # Módulo compartilhado Kotlin Multiplatform
│   └── src/
│       ├── commonMain/         # UI em Compose, ViewModels (ui), regras (domain) e dados (data)
│       ├── androidMain/        # Implementações específicas do Android (actual)
│       ├── iosMain/            # Estrutura preparada para o iOS futuro (actual)
│       └── commonTest/         # Testes unitários compartilhados
├── gradle/libs.versions.toml   # Catálogo central de versões das bibliotecas
└── .github/workflows/          # Automação gratuita (testes + geração de APK no GitHub Actions)
```

---

## Como Rodar e Testar

### 1. Pelo Android Studio
1. Abra a pasta do projeto no **Android Studio**.
2. Confirme em `Settings > Build, Execution, Deployment > Build Tools > Gradle` que o **Gradle JDK** está apontando para o JDK embutido (`jbr-25` ou Java 21+).
3. Selecione a configuração **`androidApp`**, escolha seu emulador ou celular e clique em **Run**.

### 2. Pelo Terminal (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :androidApp:assembleDebug :composeApp:testAndroidHostTest
```

### 3. Atualizações pelo GitHub (APK para testar no celular)
A cada atualização enviada para a branch `main`, o **GitHub Actions** executa os testes unitários e gera o arquivo **`Mashle-debug.apk`** automaticamente na aba **Actions** do repositório.
Ao criar uma tag de versão (ex.: `v0.1.0`), uma **Release** também é publicada automaticamente com o APK pronto para download.

---

## Progresso do MVP

- [x] **Etapa 0:** Preparação do ambiente, projeto base KMP, segurança base, README e CI
- [x] **Etapa 1:** Tema Material 3 (claro/escuro), Koin inicial e navegação
- [x] **Etapa 2:** Banco de dados local (SQLDelight) e preferências
- [x] **Etapa 3:** Onboarding (primeiro acesso) + pop-up de atualização em builds de teste
- [x] **Etapa 4:** Registro de peso com data/hora e nota opcional
- [x] **Etapa 5:** Registro de medidas corporais (cintura, quadril, peito, braço, coxa e pescoço)
- [x] **Etapa 6:** Tela inicial com IMC, progresso até a meta e gráfico em Canvas (7d, 30d, 3m, tudo)
- [x] **Etapa 7:** Histórico de registros com filtros, edição e exclusão com confirmação
- [x] **Etapa 8:** Configurações (unidades, tema, editar meta e apagar todos os dados)
- [x] **Etapa 9:** Criptografia do banco com SQLCipher + Android Keystore (com migração segura)
- [x] **Etapa 10:** Bloqueio nativo por biometria/PIN (`BiometricPrompt`) ao ir para segundo plano
- [x] **Etapa 11:** Testes unitários completos, verificação de build release com R8 e revisão final de segurança

### Evolução v2.0 — Conta Firebase, Perfil Social, Amigos e Conquistas
- [x] **Etapa 12:** Firebase Auth (E-mail/Senha e Google via Credential Manager) com login obrigatório
- [x] **Etapa 13:** Sincronização segura na nuvem (Firestore privado + offline-first + `firestore.rules`)
- [x] **Etapa 14:** Logo oficial nos ícones + tela de login estilizada + sincronização automática + Perfil social (`@usuario`), privacidade configurável e Conquistas
- [x] **Etapa 15:** Amigos (busca por `@usuario`, convites, aceitar/recusar, remover) e Feed de Conquistas com reações (`👏` `🔥` `💪`)
- [ ] **Etapa 16:** Regras de segurança (`firestore.rules`), exclusão completa de conta e testes finais
