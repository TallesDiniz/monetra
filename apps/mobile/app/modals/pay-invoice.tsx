import { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  brDateToIso,
  extractDigitsToCents,
  formatCurrency,
  formatMonthYearPtBr,
  formatShortPtBrDate,
  getTodayIsoDate,
  isoToBrDate,
  maskBrDateInput,
  validateInvoicePaymentForm,
  type AccountResponse,
  type InvoicePaymentFormErrors,
} from '@financas/shared';
import { accountsApi, creditCardsApi } from '../../services/api';

function parseYearMonthLabel(yearMonth: string | undefined): string {
  if (!yearMonth || !/^\d{4}-\d{2}$/.test(yearMonth)) {
    return yearMonth ?? '';
  }
  const [y, m] = yearMonth.split('-').map((v) => Number.parseInt(v, 10));
  return formatMonthYearPtBr(y, m);
}

export default function PayInvoiceModalScreen() {
  const router = useRouter();
  const params = useLocalSearchParams<{
    invoiceId?: string;
    cardName?: string;
    yearMonth?: string;
    totalAmountCents?: string;
    paidAmountCents?: string;
    remainingAmountCents?: string;
    dueDate?: string;
  }>();

  const invoiceId = params.invoiceId ? Number(params.invoiceId) : NaN;
  const totalAmountCents = params.totalAmountCents
    ? Number(params.totalAmountCents)
    : 0;
  const paidAmountCents = params.paidAmountCents
    ? Number(params.paidAmountCents)
    : 0;
  const remainingAmountCents = params.remainingAmountCents
    ? Number(params.remainingAmountCents)
    : 0;
  const cardName = params.cardName ?? 'Cartão';
  const yearMonthLabel = parseYearMonthLabel(params.yearMonth);
  const dueDate = params.dueDate ?? '';

  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [accountId, setAccountId] = useState<number | null>(null);
  const [amountCents, setAmountCents] = useState<number>(
    Number.isInteger(remainingAmountCents) && remainingAmountCents > 0
      ? remainingAmountCents
      : 0
  );
  const [paymentDate, setPaymentDate] = useState<string>(
    isoToBrDate(getTodayIsoDate())
  );

  const [isLoadingAccounts, setIsLoadingAccounts] = useState(true);
  const [fieldErrors, setFieldErrors] = useState<InvoicePaymentFormErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const selectedAccount =
    accounts.find((acc) => acc.id === accountId) ?? null;

  useEffect(() => {
    let active = true;

    async function loadAccounts() {
      setIsLoadingAccounts(true);
      setFormError(null);
      try {
        const activeAccounts = await accountsApi.list(false);
        if (!active) {
          return;
        }
        setAccounts(activeAccounts);
        if (activeAccounts.length > 0) {
          setAccountId(activeAccounts[0].id);
        }
      } catch (err) {
        if (!active) {
          return;
        }
        setFormError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar suas contas.'
        );
      } finally {
        if (active) {
          setIsLoadingAccounts(false);
        }
      }
    }

    void loadAccounts();
    return () => {
      active = false;
    };
  }, []);

  async function handleSubmit() {
    setFormError(null);

    if (!Number.isInteger(invoiceId) || invoiceId <= 0) {
      setFormError('Fatura inválida.');
      return;
    }

    const isoPaymentDate = brDateToIso(paymentDate);
    const errors = validateInvoicePaymentForm({
      accountId,
      amountCents,
      remainingAmountCents,
      paymentDate: isoPaymentDate ?? '',
    });
    if (errors.paymentDate) {
      errors.paymentDate = 'Informe uma data válida no formato dd-mm-aaaa.';
    }
    setFieldErrors(errors);

    if (Object.keys(errors).length > 0 || accountId === null || !isoPaymentDate) {
      return;
    }

    setIsSubmitting(true);
    try {
      await creditCardsApi.payInvoice(invoiceId, {
        accountId,
        amountCents,
        paymentDate: isoPaymentDate,
      });
      router.back();
    } catch (err) {
      setFormError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível registrar o pagamento.'
      );
    } finally {
      setIsSubmitting(false);
    }
  }

  const remainingAfterCents = Math.max(0, remainingAmountCents - amountCents);
  const isPartialPayment =
    amountCents > 0 && amountCents < remainingAmountCents;
  const isFullPayment =
    amountCents > 0 && amountCents === remainingAmountCents;

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <KeyboardAvoidingView
        style={{ flex: 1, minHeight: 0 }}
        className="flex-1 min-h-0 bg-brand-black"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View className="px-6 pt-6 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <Pressable
              onPress={() => router.back()}
              className="w-10 h-10 rounded-full bg-neutral-900 border border-neutral-800 items-center justify-center active:opacity-80"
            >
              <Ionicons name="close" size={20} color="#FFFFFF" />
            </Pressable>

            <Text className="font-poppins-semibold text-white text-base">
              Pagar fatura
            </Text>

            <View className="w-10" />
          </View>

          <View className="mt-5 bg-neutral-900 rounded-2xl p-4 border border-neutral-800">
            <Text className="font-poppins-semibold text-white text-sm">
              {cardName} · {yearMonthLabel}
            </Text>
            {dueDate ? (
              <Text className="font-poppins text-neutral-400 text-xs mt-0.5">
                Vence em {formatShortPtBrDate(dueDate)}
              </Text>
            ) : null}

            <View className="flex-row items-center justify-between mt-4 pt-3 border-t border-neutral-800">
              <View>
                <Text className="font-poppins text-neutral-400 text-[11px]">
                  Total da fatura
                </Text>
                <Text className="font-poppins-semibold text-white text-sm mt-0.5">
                  {formatCurrency(totalAmountCents)}
                </Text>
              </View>
              <View>
                <Text className="font-poppins text-neutral-400 text-[11px]">
                  Já pago
                </Text>
                <Text className="font-poppins-semibold text-white text-sm mt-0.5">
                  {formatCurrency(paidAmountCents)}
                </Text>
              </View>
              <View className="items-end">
                <Text className="font-poppins text-neutral-400 text-[11px]">
                  Restante
                </Text>
                <Text className="font-poppins-bold text-white text-sm mt-0.5">
                  {formatCurrency(remainingAmountCents)}
                </Text>
              </View>
            </View>
          </View>
        </View>

        <View
          style={{ flex: 1, minHeight: 0 }}
          className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden"
        >
          {isLoadingAccounts ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : (
            <ScrollView
              style={{ flex: 1, minHeight: 0 }}
              showsVerticalScrollIndicator={false}
              contentContainerStyle={{ paddingBottom: 48 }}
            >
              {formError ? (
                <View className="mb-4 rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                  <Text className="font-poppins-medium text-brand-black text-xs">
                    {formError}
                  </Text>
                </View>
              ) : null}

              <View className="mb-5">
                <View className="flex-row items-center justify-between mb-2">
                  <Text className="font-poppins-medium text-brand-black text-xs">
                    Valor do pagamento
                  </Text>
                  {amountCents !== remainingAmountCents &&
                  remainingAmountCents > 0 ? (
                    <Pressable
                      onPress={() => {
                        setAmountCents(remainingAmountCents);
                        setFieldErrors((prev) => ({
                          ...prev,
                          amountCents: undefined,
                        }));
                      }}
                      className="bg-brand-black rounded-full px-3 py-1 active:opacity-80"
                    >
                      <Text className="font-poppins-medium text-white text-[11px]">
                        Pagar total
                      </Text>
                    </Pressable>
                  ) : null}
                </View>

                <TextInput
                  value={formatCurrency(amountCents)}
                  onChangeText={(text) => {
                    setAmountCents(extractDigitsToCents(text));
                    setFieldErrors((prev) => ({
                      ...prev,
                      amountCents: undefined,
                    }));
                  }}
                  keyboardType="numeric"
                  className="bg-white border border-brand-border rounded-2xl px-4 py-4 font-poppins-bold text-brand-black text-2xl"
                />

                {fieldErrors.amountCents ? (
                  <Text className="font-poppins text-brand-black text-xs mt-1.5">
                    {fieldErrors.amountCents}
                  </Text>
                ) : isFullPayment ? (
                  <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                    Pagamento total — esta fatura será marcada como paga.
                  </Text>
                ) : isPartialPayment ? (
                  <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                    Pagamento parcial — restarão{' '}
                    {formatCurrency(remainingAfterCents)} nesta mesma fatura.
                  </Text>
                ) : null}
              </View>

              <View className="mb-5">
                <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                  Conta de pagamento
                </Text>

                {accounts.length === 0 ? (
                  <View className="bg-brand-card border border-brand-border rounded-2xl p-4">
                    <Text className="font-poppins text-brand-muted text-xs">
                      Nenhuma conta ativa encontrada.
                    </Text>
                  </View>
                ) : (
                  <View className="gap-2.5">
                    {accounts.map((acc) => {
                      const active = acc.id === accountId;
                      return (
                        <Pressable
                          key={acc.id}
                          onPress={() => {
                            setAccountId(acc.id);
                            setFieldErrors((prev) => ({
                              ...prev,
                              accountId: undefined,
                            }));
                          }}
                          className={
                            active
                              ? 'flex-row items-center justify-between bg-brand-black rounded-2xl px-4 py-3.5'
                              : 'flex-row items-center justify-between bg-white border border-brand-border rounded-2xl px-4 py-3.5'
                          }
                        >
                          <View className="flex-row items-center flex-1 pr-3">
                            <View
                              className={
                                active
                                  ? 'w-9 h-9 rounded-xl bg-neutral-800 items-center justify-center mr-3'
                                  : 'w-9 h-9 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3'
                              }
                            >
                              <Ionicons
                                name="wallet-outline"
                                size={16}
                                color={active ? '#FFFFFF' : '#0A0A0A'}
                              />
                            </View>
                            <Text
                              numberOfLines={1}
                              className={
                                active
                                  ? 'font-poppins-semibold text-white text-sm'
                                  : 'font-poppins-medium text-brand-black text-sm'
                              }
                            >
                              {acc.name}
                            </Text>
                          </View>

                          <Text
                            className={
                              active
                                ? 'font-poppins-semibold text-white text-sm'
                                : 'font-poppins-semibold text-brand-black text-sm'
                            }
                          >
                            {formatCurrency(acc.currentBalanceCents)}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                )}

                {fieldErrors.accountId ? (
                  <Text className="font-poppins text-brand-black text-xs mt-1.5">
                    {fieldErrors.accountId}
                  </Text>
                ) : selectedAccount && amountCents > 0 ? (
                  <Text className="font-poppins text-brand-muted text-xs mt-2">
                    Saldo em {selectedAccount.name} após pagamento:{' '}
                    {formatCurrency(
                      selectedAccount.currentBalanceCents - amountCents
                    )}
                  </Text>
                ) : null}
              </View>

              <View className="mb-6">
                <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                  Data do pagamento (dd-mm-aaaa)
                </Text>
                <TextInput
                  value={paymentDate}
                  onChangeText={(text) => {
                    setPaymentDate(maskBrDateInput(text));
                    setFieldErrors((prev) => ({
                      ...prev,
                      paymentDate: undefined,
                    }));
                  }}
                  keyboardType="number-pad"
                  placeholder="13-12-2026"
                  placeholderTextColor="#737373"
                  autoCapitalize="none"
                  className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-base"
                />
                {fieldErrors.paymentDate ? (
                  <Text className="font-poppins text-brand-black text-xs mt-1.5">
                    {fieldErrors.paymentDate}
                  </Text>
                ) : (
                  <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                    As despesas do cartão entram nos gráficos no mês desta data.
                  </Text>
                )}
              </View>

              <Pressable
                disabled={isSubmitting || accounts.length === 0}
                onPress={() => void handleSubmit()}
                className="bg-brand-black rounded-full py-4 items-center active:opacity-80 disabled:opacity-50"
              >
                {isSubmitting ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Confirmar pagamento
                  </Text>
                )}
              </Pressable>
            </ScrollView>
          )}
        </View>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
