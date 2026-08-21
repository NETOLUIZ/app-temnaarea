# Plano de Redesenho - Interface Moderna Tem na Área

Este plano detalha a refatoração completa da interface do aplicativo para seguir a nova identidade visual (Roxo/Branco/Destaques), mantendo toda a lógica de funcionamento atual.

## User Review Required

> [!IMPORTANT]
> **Ícone do Aplicativo:** Vou configurar a imagem `logo_temnaarea.png` como ícone de inicialização. Note que ícones adaptativos do Android geralmente funcionam melhor com uma camada de fundo separada, mas usarei a imagem fornecida diretamente para garantir a fidelidade à marca.

## Open Questions

- Você tem as fontes "Poppins" ou "Nunito" instaladas no projeto? Se não, usarei a fonte padrão do sistema (Roboto/Inter) que já possui um visual moderno e limpo, ou posso tentar importar fontes via Google Fonts se o projeto permitir.

## Proposed Changes

### [Componente] Identidade Visual (Cores e Temas)

#### [MODIFY] [colors.xml](file:///C:/Users/talit/StudioProjects/app-temnaarea/app/src/main/res/values/colors.xml)
- Definir a paleta 60/30/10:
    - `#17102F` (Fundo/Roxo Profundo)
    - `#F7F5FA` (Textos/Lilás Claro)
    - `#FFD21C` (Destaque Amarelo)
    - `#E50068` (Destaque Magenta)

#### [MODIFY] [themes.xml](file:///C:/Users/talit/StudioProjects/app-temnaarea/app/src/main/res/values/themes.xml)
- Atualizar o tema para usar as novas cores como base.
- Configurar a barra de status para combinar com o novo fundo escuro.

---

### [Componente] Layout Principal

#### [MODIFY] [activity_main.xml](file:///C:/Users/talit/StudioProjects/app-temnaarea/app/src/main/res/layout/activity_main.xml)
- **Fundo:** Implementar o gradiente roxo escuro com elementos visuais sutis.
- **Cabeçalho:** Logo centralizada, título "Tem na **Área**" com cores dinâmicas e subtítulo.
- **Card Central:** Novo design com bordas arredondadas, fundo roxo médio e ícone de estabelecimento.
- **Input:** Estilo personalizado com borda amarela no foco e sufixo `.temnaarea.site`.
- **Botões:**
    - Botão Admin: Magenta com ícone de cadeado e seta.
    - Botão Cardápio: Estilo outline roxo com ícone de olho.
    - Botão Impressora: Posicionado abaixo do card, estilo minimalista com ícone Bluetooth.

---

### [Componente] Manifesto e Ícones

#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/talit/StudioProjects/app-temnaarea/app/src/main/AndroidManifest.xml)
- Alterar `android:icon` e `android:roundIcon` para usar o recurso da logo.

---

### [Componente] Lógica de UI

#### [MODIFY] [MainActivity.kt](file:///C:/Users/talit/StudioProjects/app-temnaarea/app/src/main/java/com/temnaarea/app/ui/MainActivity.kt)
- Ajustar as referências de ViewBinding caso algum ID seja alterado para melhor semântica.
- Implementar as micro-animações de toque e foco nos campos.

## Plano de Verificação

### Verificação Manual
1. **Fidelidade Visual:** Comparar o app rodando com a imagem de referência fornecida.
2. **Responsividade:** Testar em modo retrato e em diferentes tamanhos de tela (celular e tablet).
3. **Funcionalidades:** Garantir que o botão de Impressora abre a tela de configuração e que o login continua funcionando.
4. **Ícone:** Verificar se o ícone do app na tela inicial do celular mudou para a logo nova.
