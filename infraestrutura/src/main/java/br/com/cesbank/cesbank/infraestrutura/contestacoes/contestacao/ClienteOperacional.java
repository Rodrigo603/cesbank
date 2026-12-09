package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;

/**
 * Traduz o login, que identifica o dono da contestação, no cliente que a F002 grava nas contas e
 * transferências. Segue a mesma regra de {@code ClienteOperacoesSessaoConsulta}: só um vínculo provisionado
 * pela abertura de conta (F005) muda a identidade; contas antigas continuam identificadas pelo login.
 */
final class ClienteOperacional {
	private final Optional<IVinculoAcessoCadastro> vinculos;

	ClienteOperacional(Optional<IVinculoAcessoCadastro> vinculos) {
		this.vinculos = Objects.requireNonNull(vinculos);
	}

	String doLogin(String login) {
		Objects.requireNonNull(login);
		return vinculos.flatMap(v -> v.porLogin(login)).map(Object::toString).orElse(login);
	}
}
