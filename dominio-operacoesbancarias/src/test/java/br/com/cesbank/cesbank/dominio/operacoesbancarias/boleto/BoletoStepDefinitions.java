package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.ComprovanteBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.CondicoesCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Liquidado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Previa;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Programado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IAgendamentoPagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IOperacoesContaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;

public class BoletoStepDefinitions {
    private static final String CLIENTE = "cliente";
    private static final String BENEFICIARIO = "beneficiario";
    private static final String CONTA = "conta";
    private static final String AGENDAMENTO = "agendamento";
    private static final UUID REQUISICAO = UUID.fromString("5875ca45-8b68-4353-abda-a3eb0425bf6d");
    private static final String CODIGO = "00197164700000100000500940144816060680935031";
    private static final BoletoIdentificador ID = new BoletoIdentificador("9e7c0d9f-a378-40de-bac8-c75f17510026");
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);
    private static final LocalDate VENCIMENTO = HOJE.plusDays(1);
    private static final Instant ANTES_DO_CORTE = Instant.parse("2026-11-30T16:30:00Z");
    private static final Instant APOS_O_CORTE = ANTES_DO_CORTE.plusSeconds(1);
    private static final BigDecimal NOMINAL = new BigDecimal("100.00");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final IBoletoRepositorio boletos = mock(IBoletoRepositorio.class);
    private final IPagamentoBoletoRepositorio pagamentos = mock(IPagamentoBoletoRepositorio.class);
    private final IRejeicaoBoletoRepositorio rejeicoes = mock(IRejeicaoBoletoRepositorio.class);
    private final IRegistroCobrancaBoleto registro = mock(IRegistroCobrancaBoleto.class);
    private final IOperacoesContaBoleto contas = mock(IOperacoesContaBoleto.class);
    private final IAgendamentoPagamentoBoleto agendamentos = mock(IAgendamentoPagamentoBoleto.class);
    private final IAvisoRejeicaoBoleto avisos = mock(IAvisoRejeicaoBoleto.class);
    private final ITransacaoBoleto transacao = new ITransacaoBoleto() {
        @Override
        public <T> T executar(Supplier<T> operacao) {
            return operacao.get();
        }
    };
    private final ISegurancaServico seguranca = mock(ISegurancaServico.class);
    private final BoletoServico consulta = new BoletoServico(seguranca, boletos);
    private final PagamentoBoletoServico liquidacao = new PagamentoBoletoServico(seguranca, boletos, pagamentos, rejeicoes, Optional.of(registro),
            Optional.of(contas), mock(IContaBancariaRepositorio.class), Optional.of(agendamentos), transacao,
            Optional.of(new PoliticaLiquidacaoBoleto()));
    private final RejeicaoBoletoServico rejeicaoServico =
            new RejeicaoBoletoServico(seguranca, boletos, rejeicoes, Optional.of(registro), Optional.of(avisos), transacao);
    private Boleto boleto;
    private Boleto boletoPorCodigo;
    private RejeicaoBoleto rejeicao;
    private PagamentoBoleto pagamento;
    private Programado agendamento;
    private Previa previa;
    private RuntimeException erro;
    private Instant agora = ANTES_DO_CORTE;
    private String codigoInformado = CODIGO;

    public BoletoStepDefinitions() {
        when(seguranca.possuiAutorizacao("USUARIO")).thenReturn(true);
    }

    @Dado("^um boleto (?:válido com vencimento e valor nominal no código|elegível para pagamento na data de execução|válido cujo vencimento ainda é futuro|pagável e uma conta com saldo e limite suficientes|em aberto (?:na lista vinculada|vinculado) ao CPF do cliente)$")
    public void boletoEmAberto() {
        configurarBoleto(CODIGO);
    }

    @Dado("um boleto pagável e o horário limite de liquidação já encerrado")
    public void depoisDoCorte() {
        boletoEmAberto();
        agora = APOS_O_CORTE;
    }

    @Dado("um boleto com erro no verificador {}")
    public void digitoIncorreto(String campo) {
        Map<String, Integer> posicoes = Map.of("do primeiro campo", 9, "do segundo campo", 20,
                "do terceiro campo", 31, "geral do código de barras", 32);
        int posicao = posicoes.get(campo);
        String linha = new LinhaDigitavel(CODIGO).toString();
        char invalido = linha.charAt(posicao) == '0' ? '1' : '0';
        codigoInformado = linha.substring(0, posicao) + invalido + linha.substring(posicao + 1);
    }

    @Dado("um boleto já liquidado a partir de sua linha digitável")
    public void boletoJaLiquidado() {
        configurarBoleto(new LinhaDigitavel(CODIGO).toString());
        pagamento = efetivar();
    }

    @Dado("um boleto com condições de multa, juros e desconto")
    public void boletoComEncargos() {
        boletoEmAberto();
        when(registro.consultarCondicoes(ID)).thenReturn(new CondicoesCobrancaBoleto(VENCIMENTO.plusDays(3),
                new BigDecimal("2.00"), new BigDecimal("0.30"),
                Optional.of(new CondicoesCobrancaBoleto.Desconto(new BigDecimal("5.00"), HOJE))));
    }

    @Dado("um boleto cujo prazo aceito para pagamento de vencido expirou")
    public void boletoForaDoPrazo() {
        boletoEmAberto();
        agora = Instant.parse("2026-12-04T15:00:00Z");
    }

    @Dado("^a conta pagadora (?:está com (saldo disponível insuficiente|limite diário insuficiente)|ainda não tem (saldo) para o pagamento)$")
    public void configurarRecusa(String restricao, String faltaSaldo) {
        String codigo = "limite diário insuficiente".equals(restricao) && faltaSaldo == null
                ? "LimiteDiarioExcedido" : "SaldoInsuficiente";
        doThrow(new IllegalStateException(codigo)).when(contas).debitar(any());
    }

    @Dado("um pagamento agendado para amanhã")
    public void pagamentoAgendado() {
        boletoEmAberto();
        agendar();
    }

    @Dado("um boleto rejeitado com prazo para recurso em aberto")
    public void boletoRejeitado() {
        boletoEmAberto();
        rejeitar();
    }

    @Dado("^um boleto rejeitado recorrido(?:, ainda dentro do prazo aceito para pagamento)?$")
    public void boletoRecorrido() {
        boletoRejeitado();
        enviarRecurso();
    }

    @Quando("o cliente informar o código do boleto")
    public void informarCodigo() {
        capturarErro(() -> consulta.consultarPorCodigo(codigoInformado));
    }

    @Quando("o cliente informar a linha digitável")
    public void informarLinha() {
        boletoPorCodigo = consulta.consultarPorCodigo(new LinhaDigitavel(CODIGO).toString());
    }

    @Quando("o cliente tentar pagar pelo código de barras equivalente")
    public void tentarPagarPorBarras() {
        assertEquals(boleto, consulta.consultarPorCodigo(CODIGO));
        capturarErro(this::efetivar);
    }

    @Quando("a data efetiva de liquidação for diferente da data da consulta")
    public void dataEfetivaDiferente() {
        assertEquals(new BigDecimal("95.00"), consultarPrevia().valores().total());
        agora = APOS_O_CORTE;
        previa = consultarPrevia();
    }

    @Quando("o cliente tentar iniciar o pagamento")
    public void tentarIniciar() {
        capturarErro(this::consultarPrevia);
    }

    @Quando("o cliente abrir a confirmação de pagamento")
    public void abrirConfirmacao() {
        previa = consultarPrevia();
    }

    @Quando("o pagamento for executado")
    public void tentarExecutar() {
        capturarErro(this::efetivar);
    }

    @Quando("a F4 solicitar a execução do pagamento agendado")
    public void executarPelaF4() {
        capturarErro(() -> liquidacao.executarAgendado(REQUISICAO, ID, CLIENTE, CONTA, Optional.empty(), NOMINAL, agora));
    }

    @Quando("a F4 repetir a mesma ocorrência após a liquidação")
    public void repetirOcorrenciaPelaF4() {
        pagamento = liquidacao.executarAgendado(REQUISICAO, ID, CLIENTE, CONTA, Optional.empty(), NOMINAL, agora);
        when(pagamentos.buscarPorIdentificador(pagamento.getIdentificador().orElseThrow())).thenReturn(pagamento);
        var repetido = liquidacao.executarAgendado(REQUISICAO, ID, CLIENTE, CONTA, Optional.empty(), NOMINAL, agora);
        assertEquals(pagamento.getIdentificador(), repetido.getIdentificador());
    }

    @Quando("o cliente solicitar o agendamento para o vencimento")
    public void agendar() {
        agendamento = liquidacao.agendar(REQUISICAO, ID, CLIENTE, CONTA, VENCIMENTO, agora);
    }

    @Quando("o cliente solicitar seu cancelamento hoje")
    public void cancelar() {
        liquidacao.cancelar(agendamento.identificador(), CLIENTE);
    }

    @Quando("o pagamento for efetivado")
    public void efetivarPagamento() {
        pagamento = efetivar();
    }

    @Quando("o cliente consultar a confirmação pela lista e pelo código do boleto")
    public void consultarPelasDuasEntradas() {
        previa = consultarPrevia();
        boletoPorCodigo = consulta.consultarPorCodigo(CODIGO);
    }

    @Quando("o cliente rejeitar o boleto e informar o motivo")
    public void rejeitar() {
        rejeicao = rejeicaoServico.rejeitar(ID, CLIENTE, "Boleto não reconhecido", HOJE, HOJE.plusDays(3));
        when(rejeicoes.buscarPorIdentificador(rejeicao.getIdentificador().orElseThrow())).thenReturn(rejeicao);
    }

    @Quando("o beneficiário do boleto enviar justificativa e anexos dentro do prazo")
    public void enviarRecurso() {
        rejeicaoServico.recorrer(ID, BENEFICIARIO,
                new RecursoBeneficiario("Compra confirmada", List.of("anexo-1"), HOJE));
    }

    @Quando("o cliente consultar as evidências e confirmar o pagamento")
    public void confirmarAposVerEvidencias() {
        consultarEvidencias();
        previa = liquidacao.consultarPrevia(ID, CLIENTE, rejeicao.getIdentificador(), agora);
    }

    @Quando("o cliente consultar as evidências e decidir manter a rejeição")
    public void manterAposVerEvidencias() {
        consultarEvidencias();
        rejeicaoServico.manter(ID, CLIENTE);
    }

    @Entao("a operação deve ser recusada com o código {string}")
    public void conferirRecusa(String codigo) {
        assertNotNull(erro);
        assertTrue(erro.getMessage().startsWith(codigo));
    }

    @Entao("a confirmação deve mostrar o vencimento e o valor nominal do código")
    public void conferirDadosDoCodigo() {
        assertEquals(VENCIMENTO, boletoPorCodigo.getVencimento());
        assertEquals(NOMINAL, boletoPorCodigo.getValorNominal());
    }

    @Entao("esses dois campos devem permanecer somente para leitura")
    public void rejeitarDadosAdulterados() {
        capturarErro(() -> new Boleto(ID, CODIGO, BENEFICIARIO, NOMINAL.add(BigDecimal.ONE), VENCIMENTO));
        conferirRecusa("BoletoInvalido");
    }

    @Entao("nenhum novo débito deve ser registrado")
    public void conferirAusenciaDeNovoDebito() {
        if (pagamento == null) {
            verify(pagamentos, never()).incluir(any());
        } else {
            verify(contas).debitar(any());
            verify(pagamentos).incluir(any());
        }
    }

    @Entao("a confirmação deve mostrar o valor calculado para a data efetiva")
    public void conferirValorDaDataEfetiva() {
        assertEquals(VENCIMENTO, previa.dataLiquidacao());
        assertEquals(NOMINAL, previa.valores().total());
    }

    @Entao("o cliente deve ser orientado a obter segunda via")
    public void orientarSegundaVia() {
        assertTrue(erro.getMessage().contains("segunda via"));
    }

    @Entao("a confirmação deve mostrar o próximo dia útil como data de liquidação")
    public void conferirDataAposCorte() {
        assertEquals(VENCIMENTO, previa.dataLiquidacao());
    }

    @Entao("o pagamento deve ficar agendado para o vencimento")
    public void conferirAgendamento() {
        assertEquals(new Programado(AGENDAMENTO, VENCIMENTO), agendamento);
        verify(agendamentos).agendar(REQUISICAO, ID, CLIENTE, CONTA, VENCIMENTO, NOMINAL, Optional.empty(), agora);
    }

    @Entao("nenhum débito deve ser efetuado no ato do agendamento")
    public void verificarQueNaoDebitouAoAgendar() {
        verify(contas, never()).debitar(any());
    }

    @Entao("o cancelamento deve ser encaminhado à F4 com o cliente solicitante")
    public void conferirCancelamento() {
        verify(agendamentos).cancelar(AGENDAMENTO, CLIENTE);
    }

    @Entao("a integração deve receber o pagamento para lançamento do tipo boleto")
    public void conferirLancamento() {
        verify(contas).debitar(pagamento);
    }

    @Entao("o comprovante deve conter código de autenticação, linha digitável, valor nominal, encargos, valor pago e data de liquidação")
    public void conferirComprovante() {
        var comprovante = ComprovanteBoleto.emitir(boleto, pagamento);
        assertFalse(comprovante.codigoAutenticacao().isBlank());
        assertEquals(new LinhaDigitavel(CODIGO).toString(), comprovante.linhaDigitavel());
        assertEquals(NOMINAL, comprovante.valorNominal());
        assertEquals(ZERO, comprovante.multa());
        assertEquals(ZERO, comprovante.juros());
        assertEquals(ZERO, comprovante.desconto());
        assertEquals(NOMINAL, comprovante.valorPago());
        assertEquals(HOJE, comprovante.dataLiquidacao());
    }

    @Entao("as duas confirmações devem mostrar os mesmos dados e condições de pagamento")
    public void conferirDadosDasDuasEntradas() {
        assertEquals(boleto.getLinhaDigitavel(), boletoPorCodigo.getLinhaDigitavel());
        assertEquals(previa, liquidacao.consultarPrevia(boletoPorCodigo.getIdentificador().orElseThrow(),
                CLIENTE, Optional.empty(), agora));
    }

    @Entao("o boleto deve permanecer visível na lista como rejeitado")
    public void conferirBoletoRejeitado() {
        assertEquals(Boleto.Situacao.REJEITADO, boletos.buscarPorIdentificador(ID).getSituacao());
    }

    @Entao("^o boleto deve (?:ficar|continuar) impedido de ser pago(?: até a decisão do cliente)?$")
    public void conferirBloqueio() {
        capturarErro(this::consultarPrevia);
        assertNotNull(erro);
        verify(contas, never()).debitar(any());
    }

    @Entao("o beneficiário deve ser notificado")
    public void conferirAviso() {
        var ordem = inOrder(rejeicoes, boletos, avisos);
        ordem.verify(rejeicoes).incluir(rejeicao);
        ordem.verify(boletos).alterar(boleto);
        ordem.verify(avisos).registrarAvisoAoBeneficiario(ID, rejeicao.getIdentificador().orElseThrow());
    }

    @Entao("o boleto deve ficar como rejeitado recorrido")
    public void conferirRecurso() {
        assertEquals(RejeicaoBoleto.Situacao.RECORRIDA, rejeicao.getSituacao());
        assertEquals(Boleto.Situacao.REJEITADO, boleto.getSituacao());
    }

    @Entao("o vencimento original deve ser preservado")
    public void conferirVencimento() {
        assertEquals(VENCIMENTO, boleto.getVencimento());
    }

    @Entao("o boleto deve ficar liquidado")
    public void conferirLiquidacao() {
        assertEquals(Boleto.Situacao.LIQUIDADO, boleto.getSituacao());
    }

    @Entao("a rejeição deve ser encerrada")
    public void conferirRejeicaoEncerrada() {
        assertEquals(RejeicaoBoleto.Situacao.ENCERRADA_POR_PAGAMENTO, rejeicao.getSituacao());
    }

    private void configurarBoleto(String codigo) {
        boleto = new Boleto(ID, codigo, BENEFICIARIO, NOMINAL, VENCIMENTO);
        when(boletos.buscarPorLinhaDigitavel(new LinhaDigitavel(codigo))).thenReturn(boleto);
        when(boletos.buscarPorIdentificador(ID)).thenReturn(boleto);
        when(boletos.bloquearPorIdentificador(ID)).thenReturn(boleto);
        when(registro.consultarCondicoes(ID)).thenReturn(new CondicoesCobrancaBoleto(VENCIMENTO, ZERO, ZERO, Optional.empty()));
        when(agendamentos.agendar(REQUISICAO, ID, CLIENTE, CONTA, VENCIMENTO, NOMINAL, Optional.empty(), ANTES_DO_CORTE))
                .thenReturn(AGENDAMENTO);
    }

    private void consultarEvidencias() {
        var evidencias = rejeicaoServico.consultarEvidencias(ID, CLIENTE);
        assertEquals("Compra confirmada", evidencias.justificativa());
        assertEquals(List.of("anexo-1"), evidencias.anexos());
    }

    private Previa consultarPrevia() {
        return liquidacao.consultarPrevia(ID, CLIENTE, Optional.empty(), agora);
    }

    private PagamentoBoleto efetivar() {
        Optional<RejeicaoBoletoIdentificador> aceita = rejeicao == null ? Optional.empty() : rejeicao.getIdentificador();
        var proposta = previa == null ? liquidacao.consultarPrevia(ID, CLIENTE, aceita, agora) : previa;
        return ((Liquidado) liquidacao.confirmar(REQUISICAO, ID, CLIENTE, CONTA, aceita, proposta, agora)).pagamento();
    }

    private void capturarErro(Runnable operacao) {
        try {
            operacao.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            erro = e;
        }
    }
}
