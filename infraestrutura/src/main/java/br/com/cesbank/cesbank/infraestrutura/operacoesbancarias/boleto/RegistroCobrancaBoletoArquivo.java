package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.CondicoesCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.CondicoesCobrancaBoleto.Desconto;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;

@Component
@ConditionalOnProperty("cesbank.boleto.registro-arquivo")
public class RegistroCobrancaBoletoArquivo implements IRegistroCobrancaBoleto, ApplicationRunner {
    private static final String CABECALHO = "identificador;codigo;pagador;beneficiario;nomeBeneficiario;"
            + "valor;vencimento;ultimaDataAceita;multa;jurosPorDia;desconto;descontoValidoAte";

    private final Map<BoletoIdentificador, Titulo> titulos;
    private final IBoletoRepositorio boletos;
    private final TransactionTemplate transacao;

    public RegistroCobrancaBoletoArquivo(@Value("${cesbank.boleto.registro-arquivo}") Resource arquivo,
            IBoletoRepositorio boletos, PlatformTransactionManager gerenciador) throws IOException {
        this.titulos = ler(arquivo);
        this.boletos = boletos;
        this.transacao = new TransactionTemplate(gerenciador);
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        transacao.executeWithoutResult(estado -> titulos.values().forEach(this::importar));
    }

    @Override
    public List<BoletoIdentificador> listarVinculados(String cliente) {
        return titulos.entrySet().stream()
                .filter(titulo -> titulo.getValue().pagador().equals(cliente))
                .map(Map.Entry::getKey)
                .sorted((primeiro, segundo) -> primeiro.toString().compareTo(segundo.toString()))
                .toList();
    }

    @Override
    public CondicoesCobrancaBoleto consultarCondicoes(BoletoIdentificador boleto) {
        return titulo(boleto).condicoes();
    }

    @Override
    public List<BoletoIdentificador> listarComoBeneficiario(String cliente) {
        return titulos.entrySet().stream().filter(titulo -> titulo.getValue().beneficiario().equals(cliente))
                .map(Map.Entry::getKey).toList();
    }

    @Override
    public void validarPagador(BoletoIdentificador boleto, String cliente) {
        if (!titulo(boleto).pagador().equals(cliente)) {
            throw new NaoAutorizadoExcecao("O cliente não é o pagador registrado para este boleto.");
        }
    }

    @Override
    public void validarBeneficiario(BoletoIdentificador boleto, String beneficiario) {
        if (!beneficiarioRegistrado(boleto).equals(beneficiario)) {
            throw new NaoAutorizadoExcecao("O cliente não é o beneficiário registrado para este boleto.");
        }
    }

    String beneficiarioRegistrado(BoletoIdentificador boleto) {
        return titulo(boleto).beneficiario();
    }

    private Titulo titulo(BoletoIdentificador boleto) {
        var titulo = titulos.get(boleto);
        if (titulo == null) {
            throw new NoSuchElementException("Título não encontrado no registro de cobrança.");
        }
        return titulo;
    }

    private void importar(Titulo titulo) {
        var novo = titulo.boleto();
        var id = novo.getIdentificador().orElseThrow();
        if (!boletos.existePorIdentificador(id)) {
            boletos.incluir(novo);
            return;
        }
        var existente = boletos.buscarPorIdentificador(id);
        Validate.validState(existente.getLinhaDigitavel().equals(novo.getLinhaDigitavel())
                && existente.getBeneficiario().equals(novo.getBeneficiario())
                && existente.getValorNominal().equals(novo.getValorNominal())
                && existente.getVencimento().equals(novo.getVencimento()),
                "O título %s do catálogo diverge do boleto persistido.", id);
    }

    private static Map<BoletoIdentificador, Titulo> ler(Resource arquivo) throws IOException {
        var titulos = new LinkedHashMap<BoletoIdentificador, Titulo>();
        var codigos = new HashSet<String>();
        try (var leitor = new BufferedReader(new InputStreamReader(arquivo.getInputStream(), StandardCharsets.UTF_8))) {
            Validate.isTrue(CABECALHO.equals(leitor.readLine()), "Cabeçalho inválido no catálogo de boletos.");
            String linha;
            for (int numero = 2; (linha = leitor.readLine()) != null; numero++) {
                if (linha.isBlank()) {
                    continue;
                }
                try {
                    var titulo = interpretar(linha);
                    var boleto = titulo.boleto();
                    var id = boleto.getIdentificador().orElseThrow();
                    Validate.isTrue(codigos.add(boleto.getLinhaDigitavel()) && titulos.putIfAbsent(id, titulo) == null,
                            "Identificador ou código de boleto duplicado.");
                } catch (IllegalArgumentException | DateTimeException erro) {
                    throw new IllegalArgumentException("Catálogo de boletos inválido na linha " + numero + ".", erro);
                }
            }
        }
        return Map.copyOf(titulos);
    }

    private static Titulo interpretar(String linha) {
        var campos = linha.split(";", -1);
        Validate.isTrue(campos.length == 12, "Informe as doze colunas do catálogo.");
        var vencimento = LocalDate.parse(campos[6]);
        var boleto = new Boleto(new BoletoIdentificador(campos[0]), campos[1], campos[4], monetario(campos[5]),
                vencimento);
        var ultimaData = LocalDate.parse(campos[7]);
        Validate.isTrue(!ultimaData.isBefore(vencimento), "A data limite antecede o vencimento.");
        Validate.isTrue(campos[10].isEmpty() == campos[11].isEmpty(), "Informe o valor e a validade do desconto.");
        var desconto = campos[10].isEmpty()
                ? Optional.<Desconto>empty()
                : Optional.of(new Desconto(monetario(campos[10]), LocalDate.parse(campos[11])));
        desconto.ifPresent(valor -> Validate.isTrue(valor.valor().compareTo(boleto.getValorNominal()) < 0,
                "O desconto precisa ser menor que o valor nominal."));
        var condicoes = new CondicoesCobrancaBoleto(ultimaData, monetario(campos[8]), monetario(campos[9]), desconto);
        return new Titulo(boleto, Validate.notBlank(campos[2], "Informe o login do pagador."),
                Validate.notBlank(campos[3], "Informe o login do beneficiário."), condicoes);
    }

    private static BigDecimal monetario(String valor) {
        Validate.matchesPattern(valor, "[0-9]+(\\.[0-9]{1,2})?", "Valor monetário inválido.");
        return new BigDecimal(valor);
    }

    private record Titulo(Boleto boleto, String pagador, String beneficiario, CondicoesCobrancaBoleto condicoes) {
    }
}
