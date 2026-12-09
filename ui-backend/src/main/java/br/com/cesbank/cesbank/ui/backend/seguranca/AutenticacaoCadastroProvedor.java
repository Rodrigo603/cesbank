package br.com.cesbank.cesbank.ui.backend.seguranca;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosClienteServico;
import java.util.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Autentica o acesso provisionado por F5 com a mesma credencial mantida em F6. */
@Component
public class AutenticacaoCadastroProvedor implements AuthenticationProvider {
  private final IVinculoAcessoCadastro vinculos;
  private final DadosClienteServico dados;
  private final UserDetailsService anteriores;
  private final PasswordEncoder codificador;

  public AutenticacaoCadastroProvedor(
      IVinculoAcessoCadastro vinculos,
      DadosClienteServico dados,
      UserDetailsService anteriores,
      PasswordEncoder codificador) {
    this.vinculos = Objects.requireNonNull(vinculos);
    this.dados = Objects.requireNonNull(dados);
    this.anteriores = Objects.requireNonNull(anteriores);
    this.codificador = Objects.requireNonNull(codificador);
  }

  @Override
  @Transactional(readOnly = true)
  public Authentication authenticate(Authentication autenticacao) {
    String login = autenticacao.getName();
    String senha = Objects.toString(autenticacao.getCredentials(), "");
    try {
      if (vinculos.porLogin(login).isPresent()) {
        if (!dados.consultar(login).getCredencial().confere(senha))
          throw new BadCredentialsException("Credenciais inválidas");
        return UsernamePasswordAuthenticationToken.authenticated(
            login, null, List.of(new SimpleGrantedAuthority("USUARIO")));
      }
      var antigo = anteriores.loadUserByUsername(login);
      if (!antigo.isEnabled()
          || !antigo.isAccountNonLocked()
          || !antigo.isAccountNonExpired()
          || !antigo.isCredentialsNonExpired()
          || !codificador.matches(senha, antigo.getPassword()))
        throw new BadCredentialsException("Credenciais inválidas");
      return UsernamePasswordAuthenticationToken.authenticated(
          login, null, antigo.getAuthorities());
    } catch (org.springframework.security.core.userdetails.UsernameNotFoundException
        | NoSuchElementException e) {
      throw new BadCredentialsException("Credenciais inválidas");
    }
  }

  @Override
  public boolean supports(Class<?> tipo) {
    return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
  }
}
