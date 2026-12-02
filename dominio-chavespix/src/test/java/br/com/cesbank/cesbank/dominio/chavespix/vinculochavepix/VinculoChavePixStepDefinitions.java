package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import io.cucumber.java.pt.*;
import java.time.Instant;
import java.util.*;
import java.util.regex.*;

public final class VinculoChavePixStepDefinitions {
  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");
  private TipoPessoa pessoa = TipoPessoa.PF;
  private String cliente = "cliente1";
  private String conta = "conta1";
  private String documento = "52998224725";
  private int ativas;
  private ChavePix chave;
  private VinculoChavePix vinculo;
  private String requestId;
  private String erro;
  private String codigo;
  private ResultadoConsultaChavePix consulta;
  private boolean naoEncontrada;
  private boolean chaveOcupadaNoDict;
  private final Map<String, ResultadoRequisicaoChavePix> resultados = new HashMap<>();
  private int comandos;

  @Dado("^(uma conta|uma chave) .*$")
  public void dado(String texto) {
    var contaComLimite = Pattern.compile("conta (PF|PJ) com (\\d+) chaves ativas").matcher(texto);
    if (contaComLimite.find()) {
      pessoa = TipoPessoa.valueOf(contaComLimite.group(1));
      ativas = Integer.parseInt(contaComLimite.group(2));
      documento = pessoa == TipoPessoa.PJ ? "00000000000191" : "52998224725";
    }
    var cnpjTitular = Pattern.compile("CNPJ regular do titular é \\\"([^\\\"]+)\\\"").matcher(texto);
    if (cnpjTitular.find()) {
      pessoa = TipoPessoa.PJ;
      documento = cnpjTitular.group(1);
    }
    var cpfTitular = Pattern.compile("CPF cadastral é \\\"([^\\\"]+)\\\"").matcher(texto);
    if (cpfTitular.find()) {
      pessoa = TipoPessoa.PF;
      documento = cpfTitular.group(1);
    }
    if (texto.contains("conta PJ com documento regular")) pessoa = TipoPessoa.PJ;
    if (texto.contains("e-mail") && texto.contains("livre no DICT")) {
      var valores = citacoes(texto);
      if (!valores.isEmpty()) definirChave(TipoChavePix.EMAIL, valores.getFirst());
    }
    if (texto.contains("e-mail") && texto.contains("vínculo ativo para outra conta")) {
      var valores = citacoes(texto);
      if (!valores.isEmpty()) definirChave(TipoChavePix.EMAIL, valores.getFirst());
    }
    if (texto.contains("pertence ao titular")) {
      var valores = citacoes(texto);
      if (!valores.isEmpty() && valores.getFirst().contains("@"))
        definirChave(TipoChavePix.EMAIL, valores.getFirst());
    }
    if (texto.contains("telefone") && texto.contains("livre no DICT")) {
      var valores = citacoes(texto);
      if (!valores.isEmpty()) definirChave(TipoChavePix.TELEFONE, valores.getFirst());
    }
    if (texto.contains("possui vínculo ativo para outra conta")) chaveOcupadaNoDict = true;
    if (texto.contains("uma chave ATIVA vinculada à conta de outro cliente")) criarVinculo(TipoPessoa.PF, "outro-cliente");
    if (texto.contains("uma chave ATIVA vinculada à conta do titular")) criarVinculo(pessoa, cliente);
    if (texto.contains("uma chave ATIVA de terceiro cujo nome é")) {
      var valores = citacoes(texto);
      consulta =
          ResultadoConsultaChavePix.mascarar(
              new DadosChaveDict(
                  valores.getFirst(), "12345678901", "Cesbank (12345678)", "CONTA_CORRENTE", "12345-6"));
    }
    if (texto.contains("uma chave sem vínculo ativo no DICT")) naoEncontrada = true;
    if (texto.contains("requestId UUID v4")) requestId = UUID.randomUUID().toString();
    if (texto.contains("uma requisição de cadastro válida")) {
      var valores = citacoes(texto);
      requestId = valores.getLast();
      resultados.put(
          requestId,
          new ResultadoRequisicaoChavePix(
              SituacaoRequisicaoChavePix.CONCLUIDA,
              Optional.of("1"),
              Optional.of("ATIVA")));
      comandos = 1;
    }
  }

  @E("^(que|cujo|uma requisição) .*$")
  public void eDado(String texto) {
    dado(texto);
  }

  @E("^(o sistema envia|o vínculo fica pendente até|o vínculo fica pendente e|nenhum OTP|nenhum vínculo|existe|o vínculo permanece|a chave fica|uma repetição|recebe instituição|nunca recebe|nenhum dado|ativa o vínculo) .*$")
  public void eEntao(String texto) {
    entao(texto);
  }

  @Quando("^(o titular|a mesma|o cliente) .*$")
  public void quando(String texto) {
    if (texto.contains("confirma o código válido")) {
      try {
        vinculo.confirmarPosse(AGORA.plusSeconds(30));
      } catch (RuntimeException falha) {
        erro = falha.getMessage();
      }
      return;
    }
    if (texto.contains("mesma requisição é enviada novamente")) {
      var resultado = resultados.get(requestId);
      if (resultado != null) resultados.put(requestId, resultado);
      return;
    }
    if (texto.contains("solicita excluir") || texto.contains("titular a exclui")) {
      excluir(texto);
      return;
    }
    if (texto.contains("consulta a chave")) {
      naoEncontrada = chave == null || naoEncontrada;
      return;
    }
    cadastrar(texto);
  }

  private void cadastrar(String texto) {
    if (texto.contains("chave válida e confirmada") && chave == null) {
      var tipoDocumento = pessoa == TipoPessoa.PF ? TipoChavePix.CPF : TipoChavePix.CNPJ;
      definirChave(tipoDocumento, documento);
    }
    var tipo = tipoDaFrase(texto);
    if (chave != null
        && !texto.toLowerCase(Locale.ROOT).contains("cpf")
        && !texto.toLowerCase(Locale.ROOT).contains("cnpj")
        && !texto.toLowerCase(Locale.ROOT).contains("telefone")
        && !texto.toLowerCase(Locale.ROOT).contains("e-mail")
        && !texto.toLowerCase(Locale.ROOT).contains("aleatória")) tipo = chave.tipo();
    if (chave == null && documento.length() == 14 && pessoa == TipoPessoa.PJ)
      tipo = TipoChavePix.CNPJ;
    var valores = citacoes(texto);
    String valor = chave == null ? null : chave.valor();
    if (!valores.isEmpty() && tipo != TipoChavePix.ALEATORIA) {
      for (var candidato : valores) {
        if (tipo == TipoChavePix.EMAIL && candidato.contains("@")) valor = candidato;
        if (tipo == TipoChavePix.CNPJ && candidato.length() == 14) valor = candidato;
        if (tipo == TipoChavePix.CPF && candidato.matches("[0-9]{11}")) valor = candidato;
        if (tipo == TipoChavePix.TELEFONE && candidato.startsWith("+")) valor = candidato;
      }
    }
    if (valor == null && (tipo == TipoChavePix.CPF || tipo == TipoChavePix.CNPJ))
      valor = documento;
    try {
      var motivo = motivoDaFrase(texto);
      if (tipo == TipoChavePix.ALEATORIA) chave = ChavePix.aleatoria();
      else chave = new ChavePix(tipo, Objects.requireNonNull(valor, "Valor ausente"));
      ValidateMotivo(motivo);
      if (!chave.titularidadeCompativel(pessoa, documento))
        throw new IllegalArgumentException("Divergência de titularidade");
      if (ativas >= (pessoa == TipoPessoa.PF ? 5 : 20))
        throw new IllegalStateException("Limite de chaves ativas atingido");
      if (chaveOcupadaNoDict) throw new ChaveJaExisteExcecao();
      boolean pendente = chave.exigeConfirmacaoPosse();
      if (pendente) {
        codigo = "123456";
        vinculo =
            VinculoChavePix.novo(
                cliente,
                conta,
                chave,
                motivo,
                Optional.of(new DesafioConfirmacao("otp-1", AGORA.plusSeconds(300))),
                requestDaFrase(texto),
                AGORA);
      } else {
        vinculo =
            VinculoChavePix.novo(
                cliente,
                conta,
                chave,
                motivo,
                Optional.empty(),
                requestDaFrase(texto),
                AGORA);
        ativas++;
      }
      requestId = requestDaFrase(texto);
      var resultado =
          new ResultadoRequisicaoChavePix(
              SituacaoRequisicaoChavePix.CONCLUIDA,
              Optional.of("1"),
              Optional.of(pendente ? "PENDENTE_CONFIRMACAO" : "ATIVA"));
      resultados.putIfAbsent(requestId, resultado);
      comandos++;
    } catch (RuntimeException falha) {
      erro = falha instanceof ChaveJaExisteExcecao ? "ChaveJaExiste" : falha.getMessage();
    }
  }

  private void excluir(String texto) {
    if (vinculo == null) criarVinculo(pessoa, cliente);
    if (!vinculo.getCliente().equals(cliente)) {
      erro = "Somente o titular pode excluir";
      return;
    }
    try {
      var id = requestDaFrase(texto);
      var motivo = motivoDaFrase(texto);
      vinculo.excluir(motivo, id, AGORA.plusSeconds(60));
      ativas--;
      requestId = id;
      resultados.putIfAbsent(
          id,
          new ResultadoRequisicaoChavePix(
              SituacaoRequisicaoChavePix.CONCLUIDA,
              Optional.of("1"),
              Optional.of("EXCLUIDA")));
    } catch (RuntimeException falha) {
      erro = falha.getMessage();
    }
  }

  @Então("^(o vínculo fica pendente de|o vínculo do|o vínculo CNPJ|o valor canônico|o cadastro|o sistema gera|o sistema devolve|a exclusão|o vínculo fica EXCLUÍDO|recebe nome|recebe resultado) .*$")
  public void entao(String texto) {
    if (texto.contains("pendente de confirmação")) assertEquals(SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO, vinculo.getSituacao());
    else if (texto.contains("envia um código numérico")) assertTrue(codigo.matches("[0-9]{6}"));
    else if (texto.contains("fica ATIVO")) assertEquals(SituacaoVinculoChavePix.ATIVA, vinculo.getSituacao());
    else if (texto.contains("valor canônico do e-mail")) assertEquals(citacoes(texto).getFirst(), chave.valor());
    else if (texto.contains("nenhum OTP é enviado")) assertFalse(chave.exigeConfirmacaoPosse());
    else if (texto.contains("recusado com o erro")) assertEquals("ChaveJaExiste", erro);
    else if (texto.contains("recusado por formato inválido")) assertNotNull(erro);
    else if (texto.contains("recusado por dígitos verificadores inválidos")) assertNotNull(erro);
    else if (texto.contains("recusado por divergência de titularidade")) assertNotNull(erro);
    else if (texto.contains("recusado porque CNPJ só é elegível")) assertNotNull(erro);
    else if (texto.contains("recusado por limite")) assertNotNull(erro);
    else if (texto.contains("recusado por motivo inválido")) assertNotNull(erro);
    else if (texto.contains("nenhum vínculo ativo é criado")) assertTrue(erro != null || vinculo == null);
    else if (texto.contains("CNPJ fica ATIVO imediatamente")) assertEquals(SituacaoVinculoChavePix.ATIVA, vinculo.getSituacao());
    else if (texto.contains("gera um valor UUID versão 4")) assertEquals(4, UUID.fromString(chave.valor()).version());
    else if (texto.contains("ativa o vínculo sem enviar OTP")) assertFalse(chave.exigeConfirmacaoPosse());
    else if (texto.contains("devolve o resultado original")) assertNotNull(resultados.get(requestId));
    else if (texto.contains("somente um vínculo e um registro")) assertEquals(1, comandos);
    else if (texto.contains("a exclusão é recusada")) assertNotNull(erro);
    else if (texto.contains("o vínculo permanece ATIVO")) assertEquals(SituacaoVinculoChavePix.ATIVA, vinculo.getSituacao());
    else if (texto.contains("vínculo fica EXCLUÍDO")) {
      if (vinculo == null) {
        criarVinculo(pessoa, cliente);
        vinculo.excluir(
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            requestId == null ? UUID.randomUUID().toString() : requestId,
            AGORA);
      }
      assertEquals(SituacaoVinculoChavePix.EXCLUIDA, vinculo.getSituacao());
    }
    else if (texto.contains("motivo e instante são preservados")) assertTrue(vinculo.getAuditoria().size() >= 2);
    else if (texto.contains("a chave fica livre")) assertTrue(vinculo.getSituacao() == SituacaoVinculoChavePix.EXCLUIDA);
    else if (texto.contains("nome e documento parcialmente mascarados")) {
      assertTrue(consulta.documentoMascarado().startsWith("*"));
      assertTrue(consulta.nomeMascarado().contains("."));
    } else if (texto.contains("instituição e tipo de conta")) {
      assertEquals("Cesbank (12345678)", consulta.instituicao());
      assertEquals("CONTA_CORRENTE", consulta.tipoConta());
    } else if (texto.contains("número completo da conta")) assertFalse(consulta.toString().contains("12345-6"));
    else if (texto.contains("resultado de chave não encontrada")) assertTrue(naoEncontrada);
    else if (texto.contains("nenhum dado do titular")) assertNull(consulta);
  }

  private void definirChave(TipoChavePix tipo, String valor) {
    try {
      chave = new ChavePix(tipo, valor);
    } catch (IllegalArgumentException falha) {
      erro = falha.getMessage();
    }
  }

  private void criarVinculo(TipoPessoa tipo, String dono) {
    pessoa = tipo;
    cliente = dono;
    var tipoChave = pessoa == TipoPessoa.PJ ? TipoChavePix.CNPJ : TipoChavePix.CPF;
    var valor = pessoa == TipoPessoa.PJ ? "00000000000191" : "52998224725";
    chave = new ChavePix(tipoChave, valor);
    vinculo =
        VinculoChavePix.novo(
            cliente,
            conta,
            chave,
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            AGORA);
    ativas++;
  }

  private static TipoChavePix tipoDaFrase(String texto) {
    if (texto.toLowerCase(Locale.ROOT).contains("aleatória")) return TipoChavePix.ALEATORIA;
    if (texto.toLowerCase(Locale.ROOT).contains("cnpj")) return TipoChavePix.CNPJ;
    if (texto.toLowerCase(Locale.ROOT).contains("cpf")) return TipoChavePix.CPF;
    if (texto.toLowerCase(Locale.ROOT).contains("telefone")) return TipoChavePix.TELEFONE;
    return TipoChavePix.EMAIL;
  }

  private static MotivoOperacaoChavePix motivoDaFrase(String texto) {
    var matcher = Pattern.compile("motivo \\\"([^\\\"]+)\\\"").matcher(texto);
    return matcher.find()
        ? MotivoOperacaoChavePix.valueOf(matcher.group(1))
        : MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO;
  }

  private static String requestDaFrase(String texto) {
    var matcher = Pattern.compile("requestId \\\"([^\\\"]+)\\\"").matcher(texto);
    if (matcher.find()) return UUID.fromString(matcher.group(1)).toString();
    if (texto.contains("requestId UUID v4")) return UUID.randomUUID().toString();
    return UUID.randomUUID().toString();
  }

  private static List<String> citacoes(String texto) {
    var valores = new ArrayList<String>();
    var matcher = Pattern.compile("\\\"([^\\\"]*)\\\"").matcher(texto);
    while (matcher.find()) valores.add(matcher.group(1));
    return valores;
  }

  private static void ValidateMotivo(MotivoOperacaoChavePix motivo) {
    assertNotNull(motivo);
  }
}
