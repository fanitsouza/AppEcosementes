# Relatório Técnico de QA e Auditoria — EcoSemente

**Data da auditoria:** 30/11/2026  
**Módulo analisado:** `:app` (`edu.ifam.br.ecosemente`)  
**SDK:** `minSdk = 24` | `compileSdk = 34` | `targetSdk = 34` | AGP `8.5.1` | Gradle `8.7`

---

## 1. Status Geral

**O aplicativo está pronto para executar sem erros?** **Sim.**

Após a inspeção do código-fonte, arquivos de configuração, manifesto, layouts XML e DAOs SQLite, foram corrigidos os erros bloqueantes de Lint e bugs críticos de ciclo de vida/UI. Todas as verificações automatizadas foram executadas novamente com sucesso:

| Tarefa Gradle | Resultado | Detalhes |
| --- | --- | --- |
| `:app:assembleDebug` | Sucesso | APK debug gerado sem erros de compilação |
| `:app:assembleDebugAndroidTest` | Sucesso | APK de testes instrumentados compilado sem erros |
| `:app:testDebugUnitTest` | Sucesso | 1 passou, 0 falharam, 0 ignorados (`ExampleUnitTest`) |
| `:app:lintDebug` | Sucesso | **0 erros** (erros bloqueantes corrigidos) |

---

## 2. Diagnóstico da Arquitetura

- **Fluxo principal ativo:**
  - `LoginActivity` (`LAUNCHER`) / `CadastroActivity` → autenticação via `SementeiraService` (`AuthAPI`: `POST auth/login`, `POST auth/cadastro`, `GET auth/me`) com persistência local de sessão em `SessaoApp` (`SharedPreferences`).
  - `MainActivity` → hospeda o `NavHostFragment` (`main_graph.xml`) com `HomeFragment` e `AccountFragment`.
  - `HomeFragment` → navega para `ListSementeActivity` → `DetalheSementeActivity` (SQLite local, GPS via `FusedLocationProviderClient`, câmera via `FileProvider` + `TakePicture`, galeria via `OpenDocument`), `NomeCientificoActivity` (SQLite local) e `AccountFragment`.
- **Configuração de ambiente:**
  - `BuildConfig.SEMENTEIRA_URL` é lido de `local.properties` (`sementeira.url`), com fallback para `http://10.0.2.2:8081/api/`.
- **Módulos legados presentes no projeto:**
  - Telas e DAOs de `Comprador` e `Venda` (`ListCompradorActivity`, `DetalheCompradorActivity`, `ListVendaActivity`, `DetalheVendaActivity`, `RetrofitService`) permanecem compilando no módulo `:app`, mas não estão conectadas aos botões da `HomeFragment`.

---

## 3. Erros Encontrados e Corrigidos

### 3.1 Erros de Lint (bloqueavam `:app:lintDebug`)

1. **`UseAppTint` em `ImageView`**
   - **Arquivo:** `app/src/main/res/layout/fragment_account.xml`
   - **Problema:** Uso de `android:tint="@color/green"` em `ImageView`, rejeitado pelo detector `androidx.appcompat`.
   - **Correção:** Adicionado o namespace `xmlns:app="http://schemas.android.com/apk/res-auto"` e alterado para `app:tint="@color/green"`.

2. **`PermissionImpliesUnsupportedChromeOsHardware` no Manifesto**
   - **Arquivo:** `app/src/main/AndroidManifest.xml`
   - **Problema:** Declaração de `android.permission.CAMERA` sem a correspondente tag `<uses-feature>` marcada como opcional.
   - **Correção:** Adicionado `<uses-feature android:name="android.hardware.camera" android:required="false" />`.

### 3.2 Bugs Críticos de Runtime, UI e Ciclo de Vida

3. **Tela principal (`MainActivity`) colapsando com altura `0dp` e sem navegação de retorno**
   - **Arquivo:** `app/src/main/res/layout/activity_main.xml`
   - **Problema:** O `FragmentContainerView` (`NavHostFragment`) possuía `android:layout_height="0dp"` com apenas `app:layout_constraintTop_toTopOf="parent"` (sem `Bottom_toBottomOf="parent"`), colapsando a área útil da tela após o login. Além disso, faltava `app:defaultNavHost="true"`, impedindo que o botão Voltar retornasse de `AccountFragment` para `HomeFragment`.
   - **Correção:** Adicionadas as constraints `Bottom`, `Start`, `End` (`layout_width="0dp"`) e `app:defaultNavHost="true"`.

4. **`NullPointerException` ao acessar SQLite antes do `open()`**
   - **Arquivos:** `app/src/main/java/edu/ifam/br/ecosemente/repository/NomeCientificoDAO.java`, `app/src/main/java/edu/ifam/br/ecosemente/repository/SementeDAO.java`
   - **Problema:** Ao rotacionar `DetalheSementeActivity`, o `TextWatcher` de `etNomePopular` era disparado durante `onRestoreInstanceState` antes de `onResume()` abrir o banco. Além disso, `ItemVendaDAO` e `DetalheVendaActivity` consultavam `SementeDAO` sem chamar `open()`.
   - **Correção:** Implementado o guarda interno `ensureOpen()` em ambos os DAOs antes de qualquer operação no banco.

5. **Bugs de rotação, GPS, câmera e limpeza de formulário em `DetalheSementeActivity`**
   - **Arquivo:** `app/src/main/java/edu/ifam/br/ecosemente/DetalheSementeActivity.java`
   - **Correções aplicadas:**
     - **Rotação em modo edição:** Garantido que `svDetalheSemente` fique `VISIBLE` e `pbDetalheSemente` fique `INVISIBLE` quando `savedInstanceState != null`, além de salvar/restaurar `latitude`, `longitude` e `nomeCientificoEncontradoId` em `onSaveInstanceState`/`onRestoreInstanceState`.
     - **GPS e permissões (Android 12+):** Adicionado `addOnFailureListener` em `fusedLocationClient.getLastLocation()` (evitando `ProgressBar` travado) e suporte à permissão `ACCESS_COARSE_LOCATION` caso o usuário conceda apenas localização aproximada.
     - **Botão Limpar:** `btnClearSementeOnClick` agora também limpa `etNomePopular` e `etTempoMedio`.
     - **Arquivo temporário da câmera:** `criarArquivoFoto()` agora valida se `getExternalFilesDir(Environment.DIRECTORY_PICTURES)` retornou `null`.

6. **Configuração frágil do `FileProvider` para fotos**
   - **Arquivo:** `app/src/main/res/xml/file_paths.xml`
   - **Problema:** Uso de `<external-path path="Android/data/edu.ifam.br.ecosemente/files/Pictures" />`, sujeito a `IllegalArgumentException` em `FileProvider.getUriForFile()` dependendo do dispositivo/perfil.
   - **Correção:** Substituído por `<external-files-path name="my_images" path="Pictures" />`, mapeamento padrão para `getExternalFilesDir(Environment.DIRECTORY_PICTURES)`.

7. **Proteção contra `NullPointerException` e `DefaultLocale` na busca de sementes**
   - **Arquivo:** `app/src/main/java/edu/ifam/br/ecosemente/ListSementeActivity.java`
   - **Correção:** Verificação de nulidade em `semente.getNome()` e `texto`, utilizando `Locale.getDefault()` em `toLowerCase(...)`.

8. **Segurança de ciclo de vida em callbacks assíncronos do Retrofit**
   - **Arquivos:** `app/src/main/java/edu/ifam/br/ecosemente/LoginActivity.java`, `app/src/main/java/edu/ifam/br/ecosemente/CadastroActivity.java`
   - **Correção:** Adicionada checagem `if (isFinishing() || isDestroyed()) return;` nos callbacks `onResponse` e `onFailure`.

9. **Normalização da URL base do Retrofit (`sementeira.url`)**
   - **Arquivo:** `app/build.gradle.kts`
   - **Correção:** Garantida a presença da barra final (`/`) em `BuildConfig.SEMENTEIRA_URL` para evitar `IllegalArgumentException` do Retrofit caso o desenvolvedor configure `local.properties` sem `/` ao final.

10. **Correções defensivas adicionais**
    - **Duplicação de `setContentView`:** Removida a segunda chamada em `ListCompradorActivity.java` e `ListVendaActivity.java`, que sobrescrevia o listener de `WindowInsets`.
    - **Vazamento de `Cursor`:** Corrigido `buscarPorId` com `try-with-resources` em `CompradorDAO.java`, `VendaDAO.java` e `ItemVendaDAO.java`.
    - **Proteção contra nulo em `DetalheCompradorActivity`:** Adicionada checagem quando `compradorDAO.buscarPorId(id)` retorna `null`.
    - **Layout e imports:** Ajustado `layout_height="wrap_content"` no `LinearLayout` dentro do `ScrollView` em `fragment_home.xml` (`ScrollViewSize`) e removidos imports não utilizados em `MainActivity.java` (incluindo `android.media.RouteListingPreference`, exclusivo de API 34).

---

## 4. Pontos de Atenção (Riscos e Recomendações)

1. **Dependência do servidor backend Sementeira no Login:**
   - A `LoginActivity` exige comunicação ativa com `POST /api/auth/login` ou `POST /api/auth/cadastro`. Sem o backend em execução, não é possível acessar a `MainActivity`.
2. **Segurança de rede e sessão:**
   - `android:usesCleartextTraffic="true"` está habilitado no `AndroidManifest.xml` (aceitável apenas em desenvolvimento local).
   - O token JWT em `SessaoApp` é armazenado em `SharedPreferences` sem criptografia e o campo `expiraEm` não é validado localmente antes das chamadas (a expiração só é tratada ao receber HTTP `401` em `AccountFragment`). Para produção, recomenda-se HTTPS + armazenamento seguro.
3. **Baixa cobertura de testes automatizados:**
   - Existem apenas os testes de template (`ExampleUnitTest` e `ExampleInstrumentedTest`). Recomenda-se adicionar testes unitários para validação de formulários, `SessaoApp` e `SementeiraService`, além de testes instrumentados para os DAOs SQLite (`SementeDAO`, `NomeCientificoDAO`).
4. **Módulos legados (`Comprador` / `Venda`) com pendências caso sejam reativados:**
   - Instanciam `RetrofitService` com IP fixo (`http://10.100.81.89:8080/api/`).
   - `VendaDAO` persiste `Date.toString()`, mas tenta fazer parse com `"yyyy-MM-dd HH:mm:ss"`.
   - `ItemVendaDAO.deletar(long id)` executa `DELETE WHERE id = ?`, porém `DetalheVendaActivity` chama esse método passando `vendaId` esperando remover todos os itens da venda.
   - `ItemVendaAdapter` calcula preço multiplicando por `0` (campo de preço foi removido da entidade `Semente`).
5. **Permissão de galeria no Android 14+ (`SelectedPhotoAccess`):**
   - O Lint alerta que `READ_MEDIA_IMAGES` não trata acesso parcial a fotos no Android 14+. Como o app já usa `ActivityResultContracts.OpenDocument` (seletor do sistema), é possível abrir imagens sem depender de `READ_MEDIA_IMAGES` em runtime no Android 13+.
6. **Comportamento do GPS em emulador (`getLastLocation()`):**
   - `DetalheSementeActivity` usa `fusedLocationClient.getLastLocation()`, que retorna `null` se não houver cache recente de localização no aparelho/emulador. Para maior robustez em campo, considere usar `getCurrentLocation(...)` como fallback quando `getLastLocation()` retornar `null`.
7. **Migração destrutiva do banco local:**
   - `BDEcoSemente.onUpgrade(...)` executa `DROP TABLE` em todas as tabelas, apagando dados locais ao incrementar `DATABASE_VERSION`.

---

## 5. Instruções de Execução

### Pré-requisitos
- Android Studio instalado com SDK **API 34** configurado em `local.properties`.
- Backend **Sementeira** rodando na porta `8081` (com os endpoints `POST /api/auth/login`, `POST /api/auth/cadastro` e `GET /api/auth/me`).
- Emulador (AVD) ou dispositivo físico com **Android 7.0 (API 24) ou superior** e **Google Play Services** (necessário para o GPS).

### Passo a passo

1. **Configurar o endereço do servidor (opcional):**
   - **Emulador Android:** Nenhuma alteração necessária. O padrão `http://10.0.2.2:8081/api/` já aponta para `localhost:8081` da máquina host.
   - **Dispositivo físico (na mesma rede Wi-Fi):** Adicione a propriedade abaixo no arquivo `local.properties` na raiz do projeto e sincronize o Gradle:
     ```properties
     sementeira.url=http://SEU_IP_LOCAL:8081/api/
     ```

2. **Compilar e instalar:**
   - **Pelo Android Studio:** Selecione o dispositivo/emulador desejado, escolha a configuração **app** e clique em **Run** (`Shift + F10`).
   - **Pelo terminal (PowerShell) na raiz do projeto:**
     ```powershell
     .\gradlew.bat installDebug
     ```

3. **Rodar verificações de qualidade (Build, Testes e Lint):**
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest lintDebug
   ```

4. **Testar captura de coordenadas no emulador:**
   - Abra **Extended Controls (`...`) → Location** no emulador e clique em **Set Location** antes de acionar **Capturar Coordenadas** na tela de cadastro/edição de semente.
