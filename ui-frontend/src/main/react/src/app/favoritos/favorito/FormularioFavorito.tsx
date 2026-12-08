import { useForm } from 'react-hook-form';
import type { Pedido, Referencias, TipoDestino } from './favorito.api';
import { nomesChave } from './favorito.api';
import estilos from './favorito.module.css';

interface Campos {
  apelido: string;
  tipo: TipoDestino;
  tipoChave: string;
  chave: string;
  instituicao: string;
  agencia: string;
  conta: string;
  documento: string;
}

interface Props {
  referencias: Referencias;
  existente?: Pedido;
  ocupado: boolean;
  enviar: (pedido: Pedido) => void;
}

export function FormularioFavorito({ referencias, existente, ocupado, enviar }: Props) {
  const {
    register,
    watch,
    handleSubmit,
    formState: { errors },
  } = useForm<Campos>({
    shouldUnregister: true,
    defaultValues: {
      apelido: existente?.apelido ?? '',
      tipo: existente?.destino.tipo ?? 'PIX',
      tipoChave: existente?.destino.tipoChave ?? 'CPF',
      chave: existente?.destino.chave ?? '',
      instituicao: existente?.destino.instituicao ?? '',
      agencia: existente?.destino.agencia ?? '',
      conta: existente?.destino.conta ?? '',
      documento: existente?.destino.documento ?? '',
    },
  });
  const tipo = watch('tipo');
  const obrigatorio = { validate: (v: string) => !!v.trim(), maxLength: 500 };
  return (
    <form
      className={estilos['cartao']}
      noValidate
      onSubmit={handleSubmit((d) =>
        enviar({
          apelido: d.apelido.trim(),
          destino:
            d.tipo === 'PIX'
              ? { tipo: 'PIX', tipoChave: d.tipoChave, chave: d.chave.trim() }
              : {
                  tipo: 'CONTA',
                  instituicao: d.instituicao.trim(),
                  agencia: d.agencia.trim(),
                  conta: d.conta.trim(),
                  documento: d.documento.trim(),
                },
        }),
      )}
    >
      <fieldset className={estilos['campos']} disabled={ocupado}>
        <label>
          Apelido
          <input {...register('apelido', { validate: (v) => !!v.trim(), maxLength: 100 })} />
        </label>
        <label>
          Tipo de destino
          <select {...register('tipo')}>
            {referencias.tipos.map((t) => (
              <option key={t} value={t}>
                {t === 'PIX' ? 'Chave Pix' : 'Dados bancários'}
              </option>
            ))}
          </select>
        </label>
        {tipo === 'PIX' ? (
          <>
            <label>
              Tipo de chave
              <select {...register('tipoChave')}>
                {referencias.tiposChave.map((t) => (
                  <option key={t} value={t}>
                    {nomesChave[t] ?? t}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Valor da chave
              <input
                {...register('chave', {
                  ...obrigatorio,
                  validate: (v) => watch('tipo') !== 'PIX' || !!v.trim(),
                })}
              />
            </label>
          </>
        ) : (
          <>
            <label>
              Instituição
              <input
                {...register('instituicao', {
                  ...obrigatorio,
                  validate: (v) => watch('tipo') !== 'CONTA' || !!v.trim(),
                })}
              />
            </label>
            <label>
              Agência
              <input
                {...register('agencia', {
                  ...obrigatorio,
                  validate: (v) => watch('tipo') !== 'CONTA' || !!v.trim(),
                })}
              />
            </label>
            <label>
              Conta
              <input
                {...register('conta', {
                  ...obrigatorio,
                  validate: (v) => watch('tipo') !== 'CONTA' || !!v.trim(),
                })}
              />
            </label>
            <label>
              Documento do titular
              <input
                {...register('documento', {
                  ...obrigatorio,
                  validate: (v) => watch('tipo') !== 'CONTA' || !!v.trim(),
                })}
              />
            </label>
          </>
        )}
        <p>
          O destino será validado antes de salvar. Alterar somente o apelido não revalida um
          favorito inválido.
        </p>
        {Object.keys(errors).length > 0 && (
          <p role="alert">Confira o apelido e os dados obrigatórios do destino.</p>
        )}
        <button type="submit">
          {ocupado ? 'Salvando…' : existente ? 'Salvar alteração' : 'Cadastrar favorito'}
        </button>
      </fieldset>
    </form>
  );
}
