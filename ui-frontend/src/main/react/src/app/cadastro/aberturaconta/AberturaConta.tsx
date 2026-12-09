import { useState } from 'react';
import { useForm, useFieldArray } from 'react-hook-form';
import type { FieldPath } from 'react-hook-form';
import { useSuspenseQuery, useMutation } from '@tanstack/react-query';
import { Link, useRouteError, useNavigate } from 'react-router';
import { mensagemErro, clienteConsultas } from '../../../d5';
import {
  consultaReferencias,
  consultaInformacoes,
  enviarCadastro,
  cpfValido,
  lerAnexo,
} from './abertura-conta.api';
import type { DadosAbertura, ResultadoAbertura } from './abertura-conta.api';
import { ResultadoAberturaConta } from './ResultadoAberturaConta';
import estilos from './abertura-conta.module.css';
export { loader } from './abertura-conta.api';
const etapas = [
  'Dados pessoais',
  'Endereço e contatos',
  'Qualificação e conta',
  'Documentos',
  'Termos e revisão',
];
const ufs = [
  'AC',
  'AL',
  'AP',
  'AM',
  'BA',
  'CE',
  'DF',
  'ES',
  'GO',
  'MA',
  'MT',
  'MS',
  'MG',
  'PA',
  'PB',
  'PR',
  'PE',
  'PI',
  'RJ',
  'RN',
  'RS',
  'RO',
  'RR',
  'SC',
  'SP',
  'SE',
  'TO',
];
export function AberturaConta() {
  const navegar = useNavigate();
  const { data: referencias } = useSuspenseQuery(consultaReferencias);
  const { data: informacoes } = useSuspenseQuery(consultaInformacoes);
  const [etapa, setEtapa] = useState(0);
  const [erro, setErro] = useState('');
  const [cpfsConjunta, setCpfsConjunta] = useState('');
  const [resultado, setResultado] = useState<ResultadoAbertura>();
  const [requisicao, setRequisicao] = useState(() => crypto.randomUUID());
  const formulario = useForm<DadosAbertura>({
    defaultValues: {
      nomeCivil: '',
      nomeSocial: '',
      cpf: '',
      nascimento: '',
      endereco: { logradouro: '', bairro: '', municipio: '', uf: '', cep: '' },
      contatos: [
        { categoria: 'TELEFONE', tipo: 'MOVEL', ddd: '', valor: '', principal: true },
        { categoria: 'EMAIL', tipo: 'EMAIL', ddd: '', valor: '', principal: true },
      ],
      qualificacao: {
        ocupacao: '',
        renda: { valor: '', periodicidade: 'MENSAL', referencia: '', descricao: '' },
      },
      documentos: referencias.documentosObrigatorios.map((tipo) => ({
        tipo,
        numero: '',
        validade: '',
        nomeArquivo: '',
        conteudoBase64: '',
      })),
      tipoConta: 'CONTA_DEPOSITO_A_VISTA',
      subtipoConta: 'INDIVIDUAL',
      cpfsCotitulares: [],
      aceitouTermos: false,
      aceitouPrivacidade: false,
    },
  });
  const { register, handleSubmit, trigger, watch, setValue, control, getValues, reset } =
    formulario;
  const contatos = useFieldArray({ control, name: 'contatos' });
  const envio = useMutation({
    mutationFn: (dados: DadosAbertura) => enviarCadastro(dados, referencias, requisicao),
    onSuccess: async (r) => {
      setResultado(r);
      await clienteConsultas.invalidateQueries({ queryKey: ['F5'] });
      navegar(
        `/cadastro/solicitacao-abertura-conta/${encodeURIComponent(r.requisicao)}/acompanhamento`,
        { replace: true },
      );
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  const campos: FieldPath<DadosAbertura>[][] = [
    ['nomeCivil', 'nomeSocial', 'cpf', 'nascimento'],
    ['endereco', 'contatos'],
    ['qualificacao', 'tipoConta', 'subtipoConta', 'cpfsCotitulares'],
    ['documentos'],
    ['aceitouTermos', 'aceitouPrivacidade'],
  ];
  async function continuar() {
    setErro('');
    if (etapa === 2 && getValues('subtipoConta') !== 'INDIVIDUAL') {
      const cpfs = cpfsConjunta.split(/[\s,;]+/).filter(Boolean);
      if (
        cpfs.length === 0 ||
        cpfs.some((c) => !cpfValido(c) || c === getValues('cpf')) ||
        new Set(cpfs).size !== cpfs.length
      ) {
        setErro(
          'Informe os CPFs válidos e distintos dos outros titulares, que já devem ter cadastro aprovado.',
        );
        return;
      }
      setValue('cpfsCotitulares', cpfs);
    } else if (etapa === 2) setValue('cpfsCotitulares', []);
    if (await trigger(campos[etapa])) setEtapa((e) => Math.min(4, e + 1));
    else setErro('Preencha corretamente os campos desta etapa.');
  }
  function principal(indice: number) {
    const lista = getValues('contatos');
    lista.forEach((c, i) => {
      if (c.categoria === lista[indice]?.categoria)
        setValue(`contatos.${i}.principal`, i === indice);
    });
  }
  async function anexar(indice: number, arquivo?: File) {
    if (!arquivo) return;
    try {
      const base64 = await lerAnexo(arquivo);
      setValue(`documentos.${indice}.conteudoBase64`, base64);
      setValue(`documentos.${indice}.nomeArquivo`, arquivo.name);
      setErro('');
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível ler o anexo.');
    }
  }
  if (resultado)
    return (
      <ResultadoAberturaConta
        resultado={resultado}
        aoNovo={() => {
          reset();
          setResultado(undefined);
          setEtapa(0);
          setErro('');
          setRequisicao(crypto.randomUUID());
        }}
      />
    );
  return (
    <main className={estilos['tela']}>
      <h1>Abrir conta</h1>
      <ol className={estilos['etapas']} aria-label="Etapas da abertura">
        {etapas.map((e, i) => (
          <li key={e} aria-current={i === etapa ? 'step' : undefined}>
            {i + 1}. <span>{e}</span>
          </li>
        ))}
      </ol>
      <form
        className={estilos['cartao']}
        noValidate
        onSubmit={handleSubmit(
          (d) => {
            setErro('');
            if (
              informacoes.versaoTermos !== referencias.versaoTermos ||
              informacoes.versaoPrivacidade !== referencias.versaoPrivacidade
            ) {
              setErro('Os termos foram atualizados. Recarregue a página e revise os novos textos.');
              return;
            }
            envio.mutate(d);
          },
          () => setErro('Revise os campos obrigatórios e os dois consentimentos.'),
        )}
      >
        <h2>{etapas[etapa]}</h2>
        {etapa === 0 && (
          <>
            <label>
              Nome civil
              <input
                autoComplete="name"
                {...register('nomeCivil', { required: true, maxLength: 70 })}
              />
            </label>
            <label>
              Nome social (opcional)
              <input {...register('nomeSocial', { maxLength: 70 })} />
            </label>
            <div className={estilos['grade']}>
              <label>
                CPF sem pontuação
                <input
                  inputMode="numeric"
                  maxLength={11}
                  {...register('cpf', { required: true, validate: cpfValido })}
                />
              </label>
              <label>
                Data de nascimento
                <input type="date" {...register('nascimento', { required: true })} />
              </label>
            </div>
            <p>
              O nome social será usado na exibição. O nome civil será preservado nos registros
              legais.
            </p>
          </>
        )}
        {etapa === 1 && (
          <>
            <label>
              CEP
              <input
                inputMode="numeric"
                {...register('endereco.cep', { required: true, pattern: /^\d{8}$/ })}
              />
            </label>
            <label>
              Rua
              <input {...register('endereco.logradouro', { required: true })} />
            </label>
            <div className={estilos['grade']}>
              <label>
                Bairro
                <input {...register('endereco.bairro', { required: true })} />
              </label>
              <label>
                Município
                <input {...register('endereco.municipio', { required: true })} />
              </label>
              <label>
                Unidade da Federação
                <select {...register('endereco.uf', { required: true })}>
                  <option value="">Selecione</option>
                  {ufs.map((uf) => (
                    <option key={uf}>{uf}</option>
                  ))}
                </select>
              </label>
            </div>
            <h2>Contatos</h2>
            {contatos.fields.map((c, i) => (
              <fieldset className={estilos['contato']} key={c.id}>
                <legend>
                  {c.categoria === 'EMAIL' ? 'E-mail' : 'Telefone'}{' '}
                  {
                    contatos.fields
                      .slice(0, i + 1)
                      .filter((contato) => contato.categoria === c.categoria).length
                  }
                </legend>
                {c.categoria === 'TELEFONE' && (
                  <div className={estilos['grade']}>
                    <label>
                      Tipo de telefone
                      <select {...register(`contatos.${i}.tipo`)}>
                        <option value="MOVEL">Móvel</option>
                        <option value="FIXO">Fixo</option>
                        <option value="OUTRO">Outro</option>
                      </select>
                    </label>
                    <label>
                      DDD
                      <input
                        inputMode="numeric"
                        {...register(`contatos.${i}.ddd`, { required: true, pattern: /^\d{2,3}$/ })}
                      />
                    </label>
                  </div>
                )}
                <label>
                  {c.categoria === 'EMAIL' ? 'Endereço de e-mail' : 'Número do telefone'}
                  <input
                    type={c.categoria === 'EMAIL' ? 'email' : 'tel'}
                    {...register(`contatos.${i}.valor`, {
                      required: true,
                      pattern: c.categoria === 'EMAIL' ? /^[^\s@]+@[^\s@]+\.[^\s@]+$/ : /^\d{8,9}$/,
                    })}
                  />
                </label>
                <label>
                  <span>
                    <input
                      type="radio"
                      name={`principal-${c.categoria}`}
                      checked={watch(`contatos.${i}.principal`)}
                      onChange={() => principal(i)}
                    />{' '}
                    Principal
                  </span>
                </label>
                {i > 1 && (
                  <button
                    className={estilos['secundario']}
                    type="button"
                    onClick={() => contatos.remove(i)}
                  >
                    Remover contato
                  </button>
                )}
              </fieldset>
            ))}
            <div className={estilos['acoes']}>
              <button
                type="button"
                className={estilos['secundario']}
                onClick={() =>
                  contatos.append({
                    categoria: 'TELEFONE',
                    tipo: 'MOVEL',
                    ddd: '',
                    valor: '',
                    principal: false,
                  })
                }
              >
                Adicionar telefone
              </button>
              <button
                type="button"
                className={estilos['secundario']}
                onClick={() =>
                  contatos.append({
                    categoria: 'EMAIL',
                    tipo: 'EMAIL',
                    ddd: '',
                    valor: '',
                    principal: false,
                  })
                }
              >
                Adicionar e-mail
              </button>
            </div>
          </>
        )}
        {etapa === 2 && (
          <>
            <label>
              Ocupação
              <select
                aria-label="Ocupação"
                {...register('qualificacao.ocupacao', { required: true })}
              >
                <option value="">Selecione a ocupação vigente</option>
                {referencias.ocupacoes.map((o) => (
                  <option key={o.codigo} value={o.codigo}>
                    {o.descricao}
                  </option>
                ))}
              </select>
            </label>
            <div className={estilos['grade']}>
              <label>
                Renda informada (R$)
                <input
                  inputMode="decimal"
                  {...register('qualificacao.renda.valor', {
                    required: true,
                    pattern: /^\d{1,15}([.,]\d{1,2})?$/,
                  })}
                />
              </label>
              <label>
                Periodicidade da renda
                <select {...register('qualificacao.renda.periodicidade')}>
                  {[
                    'DIARIA',
                    'SEMANAL',
                    'QUINZENAL',
                    'MENSAL',
                    'BIMESTRAL',
                    'TRIMESTRAL',
                    'SEMESTRAL',
                    'ANUAL',
                    'OUTROS',
                  ].map((p) => (
                    <option key={p}>{p}</option>
                  ))}
                </select>
              </label>
              <label>
                Data de referência da renda
                <input
                  type="date"
                  {...register('qualificacao.renda.referencia', { required: true })}
                />
              </label>
            </div>
            {watch('qualificacao.renda.periodicidade') === 'OUTROS' && (
              <label>
                Descrição da periodicidade
                <input {...register('qualificacao.renda.descricao', { required: true })} />
              </label>
            )}
            <label>
              Tipo de conta
              <select {...register('tipoConta')}>
                <option value="CONTA_DEPOSITO_A_VISTA">Conta de depósito à vista</option>
                <option value="CONTA_POUPANCA">Conta poupança</option>
                <option value="CONTA_PAGAMENTO_PRE_PAGA">Conta de pagamento pré-paga</option>
              </select>
            </label>
            <label>
              Subtipo
              <select
                {...register('subtipoConta', {
                  validate: (valor) => informacoes.subtiposDisponiveis.includes(valor),
                })}
              >
                <option
                  value="INDIVIDUAL"
                  disabled={!informacoes.subtiposDisponiveis.includes('INDIVIDUAL')}
                >
                  Individual
                </option>
                <option
                  value="CONJUNTA_SIMPLES"
                  disabled={!informacoes.subtiposDisponiveis.includes('CONJUNTA_SIMPLES')}
                >
                  Conjunta simples
                </option>
                <option
                  value="CONJUNTA_SOLIDARIA"
                  disabled={!informacoes.subtiposDisponiveis.includes('CONJUNTA_SOLIDARIA')}
                >
                  Conjunta solidária
                </option>
              </select>
            </label>
            {informacoes.subtiposDisponiveis.length < 3 && (
              <p role="status">{informacoes.avisoSubtipos}</p>
            )}
          </>
        )}
        {etapa === 2 && watch('subtipoConta') !== 'INDIVIDUAL' && (
          <label>
            CPFs dos outros titulares (separados por espaço)
            <textarea value={cpfsConjunta} onChange={(e) => setCpfsConjunta(e.target.value)} />
            <span>
              Todos precisam de cadastro aprovado e aceitar a abertura após entrar com seu próprio
              acesso.
            </span>
          </label>
        )}
        {etapa === 3 && (
          <>
            {referencias.documentosObrigatorios.map((tipo, i) => (
              <fieldset key={tipo}>
                <legend>{tipo}</legend>
                <label>
                  Anexo de {tipo}
                  <input
                    type="file"
                    accept=".pdf,.png,.jpg,.jpeg"
                    onChange={(e) => void anexar(i, e.target.files?.[0])}
                  />
                </label>
                <input
                  type="hidden"
                  {...register(`documentos.${i}.conteudoBase64`, { required: true })}
                />
                <p>{watch(`documentos.${i}.nomeArquivo`) || 'Nenhum arquivo anexado'}</p>
                <div className={estilos['grade']}>
                  <label>
                    Número do documento
                    <input {...register(`documentos.${i}.numero`, { required: true })} />
                  </label>
                  <label>
                    Validade do documento
                    <input
                      type="date"
                      {...register(`documentos.${i}.validade`, { required: true })}
                    />
                  </label>
                </div>
              </fieldset>
            ))}
            <p>A compatibilidade e a validade serão verificadas antes da análise.</p>
          </>
        )}
        {etapa === 4 && (
          <>
            <details>
              <summary>Termos de uso — versão {informacoes.versaoTermos}</summary>
              <p>{informacoes.termosUso}</p>
            </details>
            <details>
              <summary>Política de privacidade — versão {informacoes.versaoPrivacidade}</summary>
              <p>{informacoes.privacidade}</p>
            </details>
            <dl>
              <dt>Nome de exibição</dt>
              <dd>{watch('nomeSocial') || watch('nomeCivil')}</dd>
              <dt>Nome civil</dt>
              <dd>{watch('nomeCivil')}</dd>
              <dt>Nascimento</dt>
              <dd>{watch('nascimento')}</dd>
              <dt>CPF</dt>
              <dd>{watch('cpf')}</dd>
              <dt>Endereço</dt>
              <dd>
                {watch('endereco.logradouro')}, {watch('endereco.municipio')} —{' '}
                {watch('endereco.uf')}
              </dd>
              <dt>Qualificação</dt>
              <dd>
                {
                  referencias.ocupacoes.find((o) => o.codigo === watch('qualificacao.ocupacao'))
                    ?.descricao
                }{' '}
                · R$ {watch('qualificacao.renda.valor')} (
                {watch('qualificacao.renda.periodicidade')})
              </dd>
              <dt>Contatos</dt>
              <dd>
                {getValues('contatos').map((c, i) => (
                  <div key={i}>
                    {c.categoria === 'TELEFONE' ? `(${c.ddd}) ${c.valor}` : c.valor}
                    {c.principal ? ' · Principal' : ''}
                  </div>
                ))}
              </dd>
              <dt>Conta solicitada</dt>
              <dd>
                {watch('tipoConta').replaceAll('_', ' ')} ·{' '}
                {watch('subtipoConta').replaceAll('_', ' ')}
              </dd>
              <dt>Documentos</dt>
              <dd>
                {getValues('documentos')
                  .map((d) => d.nomeArquivo)
                  .join(', ')}
              </dd>
            </dl>
            <label>
              <span>
                <input type="checkbox" {...register('aceitouTermos', { required: true })} /> Aceito
                os termos de uso — versão {referencias.versaoTermos}
              </span>
            </label>
            <label>
              <span>
                <input type="checkbox" {...register('aceitouPrivacidade', { required: true })} />{' '}
                Aceito a política de privacidade — versão {referencias.versaoPrivacidade}
              </span>
            </label>
            <p>O horário e a origem do consentimento serão registrados no envio.</p>
          </>
        )}
        {erro && (
          <p role="alert" className={estilos['erro']}>
            {erro}
          </p>
        )}
        <div className={estilos['acoes']}>
          {etapa < 4 ? (
            <button
              type="button"
              onClick={(evento) => {
                evento.preventDefault();
                void continuar();
              }}
            >
              Continuar
            </button>
          ) : (
            <button type="submit" disabled={envio.isPending}>
              {envio.isPending ? 'Enviando cadastro…' : 'Enviar cadastro para análise'}
            </button>
          )}
          {etapa > 0 && (
            <button
              className={estilos['secundario']}
              type="button"
              disabled={envio.isPending}
              onClick={() => {
                setEtapa((e) => e - 1);
                setErro('');
              }}
            >
              Voltar
            </button>
          )}
          <Link to="/inicio">Voltar ao início</Link>
        </div>
      </form>
    </main>
  );
}
export function ErroAberturaConta() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Abrir conta</h1>
      <section className={estilos['cartao']}>
        <p className={estilos['erro']} role="alert">
          {mensagemErro(erro)}
        </p>
        <p>
          A abertura de conta está indisponível neste momento. Se você já possui um acesso, entre e
          tente novamente.
        </p>
        <Link to="/login?retorno=%2Fcadastro%2Fsolicitacao-abertura-conta%2Finclusao">
          Acessar com usuário existente
        </Link>
      </section>
    </main>
  );
}
