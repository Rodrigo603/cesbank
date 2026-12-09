package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;

@Component
public class ExpiracaoRecursoBoleto {
    private final IBoletoRepositorioJpa boletos;
    private final RejeicaoBoletoServico rejeicoes;
    private final PoliticaLiquidacaoBoleto politica;
    private final TransactionTemplate transacoes;

    public ExpiracaoRecursoBoleto(IBoletoRepositorioJpa boletos, RejeicaoBoletoServico rejeicoes,
            PoliticaLiquidacaoBoleto politica, PlatformTransactionManager gerenciador) {
        this.boletos = boletos;
        this.rejeicoes = rejeicoes;
        this.politica = politica;
        this.transacoes = new TransactionTemplate(gerenciador);
    }

    @Scheduled(cron = "${cesbank.boleto.expiracao-cron:0 0 0 * * *}", zone = "America/Sao_Paulo")
    public void encerrarVencidos() {
        var hoje = politica.dataLocal(Instant.now());
        for (var identificador : boletos.comPrazoDeRecursoEncerrado(hoje)) {
            transacoes.executeWithoutResult(estado ->
                    rejeicoes.encerrarPrazo(new BoletoIdentificador(identificador), hoje));
        }
    }
}
