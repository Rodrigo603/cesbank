import { Link } from 'react-router';
import { useState } from 'react';
import { useQuery, useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { chamarApi, mensagemErro } from '../../../d5';
import type { ResultadoAbertura } from './abertura-conta.api';
import estilos from './abertura-conta.module.css';
export function ResultadoAberturaConta({
  resultado: inicial,
  aoNovo,
}: {
  resultado: ResultadoAbertura;
  aoNovo: () => void;
}) {
  const [acessoCriado, setAcessoCriado] = useState(false);
  const acompanhamento = useQuery({
    queryKey: ['F5', 'acompanhamento', inicial.requisicao],
    queryFn: ({ signal }) =>
      chamarApi<ResultadoAbertura>(
        `/backend/cadastro/solicitacao-abertura-conta/${inicial.requisicao}/acompanhamento`,
        { signal },
      ),
    enabled: inicial.situacao === 'EM_ANALISE',
    refetchInterval: (q) =>
      q.state.data?.situacao === 'EM_ANALISE' || !q.state.data ? 5000 : false,
    retry: false,
  });
  const resultado = acompanhamento.data ?? inicial;
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<{ login: string; senha: string }>();
  const acesso = useMutation({
    mutationFn: (corpo: { login: string; senha: string }) =>
      chamarApi(
        `/backend/cadastro/solicitacao-abertura-conta/${resultado.requisicao}/ativar-acesso`,
        { method: 'POST', corpo },
      ),
    onSuccess: () => {
      reset();
      setAcessoCriado(true);
    },
  });
  const recusado = resultado.situacao === 'RECUSADA';
  return (
    <main className={estilos['tela']}>
      <h1>{recusado ? 'Cadastro recusado' : 'Resultado do cadastro'}</h1>
      <section className={estilos['cartao']}>
        <p
          className={
            recusado
              ? estilos['erro']
              : resultado.situacao === 'EM_ANALISE'
                ? estilos['pendente']
                : estilos['sucesso']
          }
        >
          {recusado
            ? 'Não foi possível aprovar o cadastro.'
            : resultado.situacao === 'CONTA_CONFIRMADA'
              ? 'A criação da sua conta foi confirmada.'
              : resultado.situacao === 'EM_ANALISE'
                ? 'Cadastro recebido. Aguarde a revisão dos documentos pelo banco.'
                : 'Cadastro aprovado; a criação da conta ainda não foi confirmada.'}
        </p>
        {resultado.situacao === 'APROVADA' && (
          <p>
            Cadastro aprovado. Crie seu acesso, entre e abra Contas conjuntas para aceitar os
            termos. A conta será criada quando todos os titulares aceitarem.
          </p>
        )}
        <dl>
          <dt>Protocolo</dt>
          <dd>{resultado.identificador}</dd>
          <dt>Nome de exibição</dt>
          <dd>{resultado.nomeExibido}</dd>
          <dt>Situação</dt>
          <dd>{resultado.situacao.replaceAll('_', ' ')}</dd>
          {resultado.decisao && (
            <>
              <dt>Motivo</dt>
              <dd>{resultado.decisao.motivo}</dd>
              <dt>Critério</dt>
              <dd>{resultado.decisao.criterio}</dd>
            </>
          )}
          {resultado.conta && (
            <>
              <dt>Conta confirmada</dt>
              <dd>{resultado.conta}</dd>
            </>
          )}
        </dl>
        {acompanhamento.isError && (
          <p role="alert">
            {mensagemErro(acompanhamento.error)}{' '}
            <button type="button" onClick={() => acompanhamento.refetch()}>
              Atualizar situação
            </button>
          </p>
        )}
        {(resultado.situacao === 'CONTA_CONFIRMADA' || resultado.situacao === 'APROVADA') &&
          !acessoCriado && (
            <form onSubmit={handleSubmit((d) => acesso.mutate(d))}>
              <h2>Crie seu acesso</h2>
              <p>
                A senha deve seguir as regras do banco: letras e números, ao menos 8 caracteres, sem
                sequências, repetições, CPF ou nascimento.
              </p>
              <label>
                Login
                <input
                  autoComplete="username"
                  {...register('login', { required: true, pattern: /^[a-z][a-z0-9._-]{2,49}$/ })}
                />
              </label>
              <label>
                Senha
                <input
                  type="password"
                  autoComplete="new-password"
                  {...register('senha', { required: true, minLength: 8 })}
                />
              </label>
              {Object.keys(errors).length > 0 && (
                <p role="alert">Informe um login válido de 3 a 50 caracteres e a senha.</p>
              )}
              {acesso.isError && <p role="alert">{mensagemErro(acesso.error)}</p>}
              <button disabled={acesso.isPending} type="submit">
                {acesso.isPending ? 'Criando acesso…' : 'Criar acesso'}
              </button>
            </form>
          )}
        {acessoCriado && (
          <p role="status">
            Acesso criado. <Link to="/login">Entrar na conta</Link>
          </p>
        )}
        {recusado && (
          <p>
            Uma solicitação recusada não pode ser reaberta. Para tentar novamente, envie uma nova
            solicitação.
          </p>
        )}
        <div className={estilos['acoes']}>
          {recusado && (
            <button type="button" onClick={aoNovo}>
              Nova solicitação
            </button>
          )}
          <Link to="/inicio">Voltar ao início</Link>
        </div>
      </section>
    </main>
  );
}
