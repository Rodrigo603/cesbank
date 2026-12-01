package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto.BoletoJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto.IBoletoRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class PagamentoBoletoRepositorio
        extends AgregadoRepositorioAbstrato<PagamentoBoletoIdentificador, PagamentoBoleto, Long, PagamentoBoletoJpa>
        implements IPagamentoBoletoRepositorio {
    private final IPagamentoBoletoRepositorioJpa pagamentos;
    private final IBoletoRepositorioJpa boletos;

    public PagamentoBoletoRepositorio(IPagamentoBoletoRepositorioJpa pagamentos, IBoletoRepositorioJpa boletos) {
        super(pagamentos, PagamentoBoletoServico.INEXISTENTE_MODELO);
        this.pagamentos = pagamentos;
        this.boletos = requireNonNull(boletos);
    }

    @Override
    public boolean existePorBoleto(BoletoIdentificador boleto) {
        return pagamentos.buscarIdentificadorPorBoleto(requireNonNull(boleto).toString()).isPresent();
    }

    @Override
    public PagamentoBoleto incluir(PagamentoBoleto pagamento) {
        var boleto = buscarBoleto(pagamento);
        return paraAgregado(pagamentos.save(new PagamentoBoletoJpa(null, pagamento, boleto)));
    }

    private BoletoJpa buscarBoleto(PagamentoBoleto pagamento) {
        return boletos.findByIdentificador(pagamento.getBoleto().toString())
                .orElseThrow(() -> new AgregadoInexistenteExcecao(BoletoServico.INEXISTENTE_MODELO.formatted(pagamento.getBoleto())));
    }

    @Override
    protected PagamentoBoletoJpa paraJpa(PagamentoBoleto pagamento) {
        var boleto = buscarBoleto(pagamento);
        return new PagamentoBoletoJpa(pagamentos.buscarChave(pagamento.getIdentificador().orElseThrow().toString())
                .orElse(null), pagamento, boleto);
    }

    @Override
    protected PagamentoBoleto paraAgregado(PagamentoBoletoJpa pagamento) {
        return pagamento.paraDominio();
    }

    @Override
    protected Long paraIdentificadorJpa(PagamentoBoletoIdentificador identificador) {
        return pagamentos.buscarChave(requireNonNull(identificador).toString())
                .orElseThrow(() -> new AgregadoInexistenteExcecao(PagamentoBoletoServico.INEXISTENTE_MODELO.formatted(identificador)));
    }

    @Override
    public boolean existePorIdentificador(PagamentoBoletoIdentificador identificador) {
        return pagamentos.buscarChave(requireNonNull(identificador).toString()).isPresent();
    }
}
