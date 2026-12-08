# Política de Privacidade — Mashle

**Última atualização:** Dezembro de 2026

A sua privacidade é prioridade no **Mashle**. Esta Política de Privacidade explica de forma simples e transparente quais dados o aplicativo utiliza, como eles são protegidos e como você pode apagá-los a qualquer momento.

---

## 1. Quais dados coletamos
Para oferecer sincronização segura entre aparelhos e recursos sociais opcionais, o Mashle armazena:
- **Dados de conta (Firebase Authentication):** e-mail, nome de exibição e identificador único da conta (login por E-mail/Senha ou Google).
- **Dados corporais privados (inseridos por você):** nome, data de nascimento, sexo, altura, meta de peso, registros de peso e medidas corporais (cintura, quadril, peito, braço, coxa e pescoço).
- **Integração opcional com Android Health Connect:** caso você autorize expressamente, o Mashle pode ler pesagens (`READ_WEIGHT`) de balanças inteligentes e apps conectados, e — somente se você tocar em enviar — gravar suas pesagens manuais (`WRITE_WEIGHT`) no Health Connect sem duplicatas. O Mashle não acessa outros tipos de dados de saúde no Health Connect.
- **Fotos de progresso 100% locais e privadas:** fotos adicionadas no comparador Antes × Depois ficam armazenadas exclusivamente na pasta privada interna do aplicativo no seu aparelho, **não aparecem na Galeria** e **nunca são enviadas para a nuvem**.
- **Perfil social opcional:** `@usuario`, nome de exibição, biografia curta, cor de avatar, lista de amizades e reações (`👏`, `🔥`, `💪`) — somente se você configurar seu `@usuario`.

---

## 2. Como seus dados são protegidos
- **Criptografia local no aparelho:** o banco de dados local é criptografado com **SQLCipher** utilizando chave gerada e protegida no **Android Keystore**, com backup automático do sistema desativado (`allowBackup="false"`).
- **Bloqueio por biometria/PIN:** você pode ativar o bloqueio nativo (`BiometricPrompt`) e a proteção de tela de aplicativos recentes (`FLAG_SECURE`).
- **Armazenamento privado na nuvem:** seus registros de saúde ficam em coleções privadas no **Cloud Firestore** (região `southamerica-east1`) protegidas por regras de segurança que permitem acesso **exclusivamente ao proprietário autenticado**.
- **Privacidade social por padrão:** no perfil social, **peso atual exato** e **variação de peso** vêm **desativados por padrão**. Quando uma opção está desligada, o campo nem sequer é gravado no perfil público.

---

## 3. O que NÃO fazemos
- **Não exibimos anúncios** e não usamos SDKs de publicidade.
- **Não vendemos nem compartilhamos** seus dados de saúde com terceiros.
- **Não realizamos rastreamento comportamental** para fins comerciais.
- Relatórios em **PDF/CSV**, lembretes locais e cartões compartilháveis são gerados **100% localmente no seu aparelho**.

---

## 4. Seus direitos e exclusão completa (LGPD / Google Play)
Dentro do próprio aplicativo, em **Configurações > Seus dados e conta**, você tem controle total para:
1. **Exportar seus dados** em formato CSV ou PDF.
2. **Apagar todos os seus dados** locais e na nuvem mantendo sua conta para recomeçar.
3. **Excluir sua conta permanentemente**, removendo sua conta do Firebase Authentication, todos os dados privados e sociais no Cloud Firestore, seu `@usuario`, suas amizades e todo o banco local do aparelho.

---

## 5. Aviso sobre estimativas de saúde
Cálculos exibidos pelo Mashle (como IMC, estimativa de percentual de gordura corporal pelo método US Navy e Relação Cintura-Altura) têm caráter exclusivamente informativo e de acompanhamento pessoal, **não substituindo avaliação médica ou nutricional**.

---

## 6. Contato
Em caso de dúvidas sobre privacidade ou proteção de dados, entre em contato pelo repositório oficial do projeto:
https://github.com/AlissonJr98/Mashle
