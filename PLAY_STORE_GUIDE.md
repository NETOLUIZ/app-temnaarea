# Guia Oficial de Publicação na Google Play Store — Tem na Área

Este documento contém o passo a passo completo para gerar o pacote de produção (**Android App Bundle - `.aab`**) e configurar a ficha do app no **Google Play Console**.

---

## 1. Geração da Chave de Assinatura (Keystore / Release Key)

Para publicar na Google Play, o aplicativo deve ser assinado digitalmente com uma chave RSA 2048-bit válida por pelo menos 25 anos.

### Comando para gerar a chave via Terminal:

```bash
keytool -genkey -v -keystore temnaarea-release.jks -alias temnaarea_release_key -keyalg RSA -keysize 2048 -validity 10000
```

*Guarde o arquivo `temnaarea-release.jks` e as senhas em um local seguro (ex: cofre de senhas). Nunca envie este arquivo para o Git!*

---

## 2. Configuração do `keystore.properties`

Crie um arquivo chamado `keystore.properties` na raiz do projeto (`c:\Users\Luiz\Desktop\app-play\keystore.properties`):

```properties
keyAlias=temnaarea_release_key
keyPassword=SuaSenhaDaChave
storeFile=temnaarea-release.jks
storePassword=SuaSenhaDoKeystore
```

---

## 3. Gerando o Pacote `.aab` (Android App Bundle)

No Android Studio:
1. Vá no menu **Build > Generate Signed Bundle / APK...**
2. Selecione **Android App Bundle** e clique em **Next**.
3. Aponte para o arquivo `temnaarea-release.jks` e digite as senhas.
4. Escolha o build variant **release**.
5. Clique em **Create**.

O arquivo final será gerado em:
`app/build/outputs/bundle/release/app-release.aab`

---

## 4. Declaração de Permissões no Google Play Console

### Permissões Bluetooth (`BLUETOOTH_CONNECT` e `BLUETOOTH_SCAN`)
Ao preencher a declaração de uso de Bluetooth no console:
* **Finalidade principal**: O aplicativo se comunica diretamente via Bluetooth com impressoras térmicas ESC/POS de 58mm/80mm para impressão de comandas e pedidos.
* **Geolocalização**: A flag `neverForLocation` está ativada no Manifest (`AndroidManifest.xml`), informando à Google Play que o Bluetooth **NÃO** é utilizado para rastreamento de localização do usuário.

---

## 5. Seção de Segurança dos Dados (Data Safety)

| Pergunta no Console | Resposta | Justificativa |
|---|---|---|
| O app coleta ou compartilha dados do usuário? | **Sim** | Dados de pedidos e autenticação inseridos pelo usuário no SaaS. |
| O app coleta localização precisa em segundo plano? | **Não** | Não há rastreamento em background na versão atual. |
| Os dados são criptografados em trânsito? | **Sim** | Toda a comunicação com o SaaS é realizada via HTTPS/TLS. |
| O usuário pode solicitar exclusão de conta? | **Sim** | Pelo portal de administração do Tem na Área. |

---

## 6. Materiais Gráficos Necessários

Para a ficha na Play Store, prepare os seguintes itens:
1. **Ícone do App**: 512 x 512 px (PNG 32-bit com canal alfa).
2. **Gráfico de Recursos (Banner)**: 1024 x 500 px (JPEG ou PNG sem transparência).
3. **Capturas de Tela (Screenshots)**:
   * Pelo menos 2 capturas de celular (1080 x 1920 ou 1080 x 2400).
   * Pelo menos 1 captura de tablet 7" ou 10" (exibindo a tela do PDV e a tela de configuração de impressora).

---

## 7. Informações de Contato e Política de Privacidade

* **Nome do Aplicativo**: Tem na Área
* **Descrição Curta**: Gestão completa para restaurantes, bares e comércios com impressão térmica direta.
* **URL da Política de Privacidade**: `https://temnaarea.site/privacidade`
