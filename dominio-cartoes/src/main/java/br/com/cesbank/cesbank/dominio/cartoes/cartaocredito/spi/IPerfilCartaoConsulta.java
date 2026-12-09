package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.time.ZonedDateTime;
import java.util.List;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.PoliticaCartao.Perfil;

public interface IPerfilCartaoConsulta {
    record Conta(String identificador, String numero) {}
    List<Conta> listarContas(String titular);
    Perfil consultar(String titular, String conta, ZonedDateTime agora);
    void bloquearConta(String titular, String conta);
}
