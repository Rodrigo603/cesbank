package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.IntegracaoBoletoIndisponivelExcecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.ComprovanteBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto.Valores;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Liquidado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Previa;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Programado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import dev.sauloaraujo.d5.framework.ui.AgregadoControladorAbstrato;
import dev.sauloaraujo.d5.framework.ui.Backend;

@RestController
@RequestMapping(Backend.PREFIXO + "operacoesbancarias/boleto")
public class BoletoControlador extends
        AgregadoControladorAbstrato<BoletoIdentificador, Boleto, BoletoAutorizacoes<Boleto>,
                BoletoProjecao, BoletoConsulta> {
    public record PreviaRecurso(LocalDate dataLiquidacao, String nominal, String multa, String juros, String desconto,
            String total) {
        static PreviaRecurso de(Previa previa) {
            Valores valores = previa.valores();
            return new PreviaRecurso(previa.dataLiquidacao(), valores.nominal().toPlainString(),
                    valores.multa().toPlainString(), valores.juros().toPlainString(), valores.desconto().toPlainString(),
                    valores.total().toPlainString());
        }

        Previa paraDominio() {
            var valores = new Valores(valorMonetario(nominal), valorMonetario(multa),
                    valorMonetario(juros), valorMonetario(desconto));
            Validate.isTrue(valores.total().equals(valorMonetario(total)), "O total informado na prévia é inválido.");
            return new Previa(dataLiquidacao, valores);
        }

        private static BigDecimal valorMonetario(String valor) {
            Validate.matchesPattern(requireNonNull(valor), "[0-9]{1,15}\\.[0-9]{2}", "Valor monetário inválido.");
            return new BigDecimal(valor);
        }
    }

    public record ConfirmacaoRequisicao(UUID requisicao, String conta, PreviaRecurso previa, @Nullable String rejeicao) {
    }

    public record AgendamentoRequisicao(UUID requisicao, String conta, LocalDate dataExecucao) {
    }

    public record MotivoRequisicao(String motivo) {
    }

    public record RecursoRequisicao(String justificativa, List<String> anexos) {
    }

    public record ConfirmacaoRecurso(String situacao, LocalDate data, @Nullable String agendamento) {
    }

    public record ComprovanteRecurso(String codigoAutenticacao, String linhaDigitavel, String valorNominal,
            String multa, String juros, String desconto, String valorPago, LocalDate dataLiquidacao) {
        static ComprovanteRecurso de(ComprovanteBoleto comprovante) {
            return new ComprovanteRecurso(comprovante.codigoAutenticacao(), comprovante.linhaDigitavel(),
                    comprovante.valorNominal().toPlainString(), comprovante.multa().toPlainString(),
                    comprovante.juros().toPlainString(), comprovante.desconto().toPlainString(),
                    comprovante.valorPago().toPlainString(), comprovante.dataLiquidacao());
        }
    }

    private final IBoletoRepositorio boletos;
    private final BoletoAplicacaoServico aplicacao;
    private final PagamentoBoletoServico pagamentos;
    private final RejeicaoBoletoServico rejeicoes;
    private final PoliticaLiquidacaoBoleto politica;
    private final int prazoRecursoDias;

    public BoletoControlador(BoletoServico boleto, BoletoAplicacaoServico aplicacao, IBoletoRepositorio boletos,
            PagamentoBoletoServico pagamentos, RejeicaoBoletoServico rejeicoes, PoliticaLiquidacaoBoleto politica,
            @Value("${cesbank.boleto.prazo-recurso-dias:0}") int prazoRecursoDias) {
        super(boleto, aplicacao);
        this.boletos = requireNonNull(boletos);
        this.aplicacao = requireNonNull(aplicacao);
        this.pagamentos = requireNonNull(pagamentos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.politica = requireNonNull(politica);
        this.prazoRecursoDias = prazoRecursoDias;
    }

    /** Mantém a resposta usada pela tela atual. Consultas com parâmetros usam a paginação D5. */
    @GetMapping(value = "pesquisa", params = {"!indicePagina", "!tamanhoPagina", "!ordenacao", "!descendente"})
    public List<BoletoProjecao> listar() {
        return aplicacao.listar();
    }

    @Override
    @GetMapping("inclusao")
    public Object inclusao() {
        throw new NaoAutorizadoExcecao("A inclusão de boletos é feita pelo registro de cobrança.");
    }

    @GetMapping("/consulta")
    public BoletoProjecao consultar(@RequestParam String codigo) {
        return aplicacao.consultar(codigo);
    }

    @GetMapping("/{identificador}/confirmacao")
    public PreviaRecurso consultarPrevia(@PathVariable BoletoIdentificador identificador,
            @RequestParam(required = false) @Nullable String rejeicao) {
        String cliente = aplicacao.clienteAutenticado();
        var previa = pagamentos.consultarPrevia(identificador, cliente, rejeicaoAceita(rejeicao), Instant.now());
        return PreviaRecurso.de(previa);
    }

    @PostMapping("/{identificador}/confirmar")
    public ConfirmacaoRecurso confirmar(@PathVariable BoletoIdentificador identificador,
            @RequestBody ConfirmacaoRequisicao requisicao) {
        String cliente = aplicacao.clienteAutenticado();
        var resultado = pagamentos.confirmar(requisicao.requisicao(), identificador, cliente, requisicao.conta(),
                rejeicaoAceita(requisicao.rejeicao()), requisicao.previa().paraDominio(), Instant.now());
        return switch (resultado) {
            case Liquidado liquidado -> new ConfirmacaoRecurso("LIQUIDADO", liquidado.pagamento().getDataLiquidacao(), null);
            case Programado programado -> programado(programado);
        };
    }

    @PostMapping("/{identificador}/agendar")
    public ConfirmacaoRecurso agendar(@PathVariable BoletoIdentificador identificador,
            @RequestBody AgendamentoRequisicao requisicao) {
        String cliente = aplicacao.clienteAutenticado();
        return programado(pagamentos.agendar(requisicao.requisicao(), identificador, cliente, requisicao.conta(),
                requisicao.dataExecucao(), Instant.now()));
    }

    @PostMapping("/agendamento/{identificador}/cancelar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable String identificador) {
        String cliente = aplicacao.clienteAutenticado();
        pagamentos.cancelar(identificador, cliente);
    }

    @GetMapping("/{identificador}/comprovante")
    public ComprovanteRecurso comprovante(@PathVariable BoletoIdentificador identificador) {
        String cliente = aplicacao.clienteAutenticado();
        return ComprovanteRecurso.de(
                aplicacao.emitirComprovante(identificador, cliente));
    }

    @GetMapping("/{identificador}/interposicao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void autorizarInterposicao(@PathVariable BoletoIdentificador identificador) {
        String beneficiario = aplicacao.clienteAutenticado();
        aplicacao.registro().validarBeneficiario(identificador, beneficiario);
        boletos.buscarPorIdentificador(identificador);
    }

    @PostMapping("/{identificador}/rejeitar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rejeitar(@PathVariable BoletoIdentificador identificador, @RequestBody MotivoRequisicao requisicao) {
        String cliente = aplicacao.clienteAutenticado();
        if (prazoRecursoDias < 1) {
            throw new IntegracaoBoletoIndisponivelExcecao("A política de prazo para recursos de boleto ainda não foi configurada.");
        }
        LocalDate hoje = politica.dataLocal(Instant.now());
        rejeicoes.rejeitar(identificador, cliente, requisicao.motivo(), hoje, hoje.plusDays(prazoRecursoDias));
    }

    @GetMapping("/{identificador}/recurso")
    public RecursoBeneficiario consultarRecurso(@PathVariable BoletoIdentificador identificador) {
        String cliente = aplicacao.clienteAutenticado();
        return rejeicoes.consultarEvidencias(identificador, cliente);
    }

    @PostMapping("/{identificador}/recorrer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recorrer(@PathVariable BoletoIdentificador identificador, @RequestBody RecursoRequisicao requisicao) {
        String beneficiario = aplicacao.clienteAutenticado();
        var recurso = new RecursoBeneficiario(requisicao.justificativa(), requisicao.anexos(),
                politica.dataLocal(Instant.now()));
        rejeicoes.recorrer(identificador, beneficiario, recurso);
    }

    @PostMapping("/{identificador}/manter")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void manter(@PathVariable BoletoIdentificador identificador) {
        String cliente = aplicacao.clienteAutenticado();
        rejeicoes.manter(identificador, cliente);
    }

    @ExceptionHandler(IntegracaoBoletoIndisponivelExcecao.class)
    ResponseEntity<Map<String, String>> integracaoIndisponivel(IntegracaoBoletoIndisponivelExcecao erro) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("mensagem", requireNonNull(erro.getMessage())));
    }

    private static ConfirmacaoRecurso programado(Programado programado) {
        return new ConfirmacaoRecurso("PROGRAMADO", programado.dataExecucao(), programado.identificador());
    }

    private static Optional<RejeicaoBoletoIdentificador> rejeicaoAceita(@Nullable String identificador) {
        return Optional.ofNullable(identificador).map(RejeicaoBoletoIdentificador::new);
    }
}
