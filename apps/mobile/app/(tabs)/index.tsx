import { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  Text,
  View,
} from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  formatCurrency,
  formatInvoiceStatusPtBr,
  formatMonthYearPtBr,
  formatShortPtBrDate,
  type AnalyticsPeriod,
  type HomeSummaryResponse,
} from '@financas/shared';
import {
  AnimatedCurrencyText,
  AnimatedProgressBar,
  FadeInView,
  SkeletonBlock,
} from '../../components/AnimatedUi';
import { useAuth } from '../../contexts/AuthContext';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { analyticsApi } from '../../services/api';
import { useDataRefresh } from '../../services/data-events';

function formatYearMonthLabel(yearMonth: string): string {
  if (!/^\d{4}-\d{2}$/.test(yearMonth)) {
    return yearMonth;
  }
  const [y, m] = yearMonth.split('-').map((v) => Number.parseInt(v, 10));
  return formatMonthYearPtBr(y, m);
}

export default function HomeScreen() {
  const { user } = useAuth();
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();
  const now = new Date();

  const [period, setPeriod] = useState<AnalyticsPeriod>('MONTH');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);

  const [summary, setSummary] = useState<HomeSummaryResponse | null>(null);
  const [showAllOpenInvoices, setShowAllOpenInvoices] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchSummary = useCallback(
    async (refreshing = false) => {
      if (refreshing) {
        setIsRefreshing(true);
      } else {
        setIsLoading(true);
      }
      setError(null);
      try {
        const data = await analyticsApi.getSummary({
          period,
          year,
          month: period === 'MONTH' ? month : undefined,
        });
        setSummary(data);
      } catch (err) {
        setError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar o resumo.'
        );
      } finally {
        setIsLoading(false);
        setIsRefreshing(false);
      }
    },
    [period, year, month]
  );

  useFocusEffect(
    useCallback(() => {
      void fetchSummary(false);
    }, [fetchSummary])
  );

  useDataRefresh(() => {
    void fetchSummary(false);
  });

  function handlePreviousPeriod() {
    if (period === 'YEAR') {
      setYear((prev) => prev - 1);
      return;
    }
    if (month === 1) {
      setMonth(12);
      setYear((prev) => prev - 1);
    } else {
      setMonth((prev) => prev - 1);
    }
  }

  function handleNextPeriod() {
    if (period === 'YEAR') {
      setYear((prev) => prev + 1);
      return;
    }
    if (month === 12) {
      setMonth(1);
      setYear((prev) => prev + 1);
    } else {
      setMonth((prev) => prev + 1);
    }
  }

  const totalBalanceCents = summary?.totalBalanceCents ?? 0;
  const periodIncomeCents = summary?.periodIncomeCents ?? 0;
  const periodExpenseCents = summary?.periodExpenseCents ?? 0;
  const expenseRatioPercent = summary?.expenseRatioPercent ?? 0;
  const totalOpenInvoicesCents = summary?.totalOpenInvoicesCents ?? 0;
  const openInvoices = summary?.openInvoices ?? [];
  const visibleOpenInvoices = showAllOpenInvoices
    ? openInvoices
    : openInvoices.slice(0, 2);
  const recentTransactions = summary?.recentTransactions ?? [];

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <View className="flex-1 pr-3">
              <Text
                numberOfLines={1}
                className="font-poppins-semibold text-white text-xl"
              >
                Olá, {user?.name ?? 'Usuário'}
              </Text>
              <Text className="font-poppins text-neutral-400 text-xs mt-0.5">
                {period === 'MONTH'
                  ? `Resumo de ${formatMonthYearPtBr(year, month)}`
                  : `Resumo do ano ${year}`}
              </Text>
            </View>

            {!isDesktop ? (
              <Pressable
                onPress={() => router.push('/modals/new-transaction')}
                className="bg-white rounded-full px-4 py-2 active:opacity-80 shrink-0"
              >
                <Text className="font-poppins-semibold text-brand-black text-xs">
                  + Nova
                </Text>
              </Pressable>
            ) : null}
          </View>

          <View className="flex-row items-center justify-between mt-6">
            <View className="flex-1 min-w-0 pr-3">
              <Text className="font-poppins text-neutral-400 text-xs">
                Saldo total
              </Text>
              <AnimatedCurrencyText
                cents={totalBalanceCents}
                numberOfLines={1}
                adjustsFontSizeToFit
                className={
                  isDesktop
                    ? 'font-poppins-bold text-white text-2xl mt-1'
                    : 'font-poppins-bold text-white text-lg mt-1'
                }
              />
            </View>

            <View className="w-px h-11 bg-neutral-700" />

            <View className="flex-1 min-w-0 pl-3">
              <Text className="font-poppins text-neutral-400 text-xs">
                Despesas
              </Text>
              <AnimatedCurrencyText
                cents={periodExpenseCents > 0 ? -periodExpenseCents : 0}
                numberOfLines={1}
                adjustsFontSizeToFit
                className={
                  isDesktop
                    ? 'font-poppins-bold text-white text-2xl mt-1'
                    : 'font-poppins-bold text-white text-lg mt-1'
                }
              />
            </View>
          </View>

          <View className="mt-5">
            <AnimatedProgressBar
              percent={periodIncomeCents > 0 ? expenseRatioPercent : 0}
              trackHeight={12}
              trackColor="#262626"
              fillColor="#FFFFFF"
            />
            <View className="flex-row items-center justify-between mt-2">
              <AnimatedCurrencyText
                cents={periodIncomeCents}
                prefix="Receitas: "
                className="font-poppins text-neutral-400 text-[11px]"
              />
              <Text className="font-poppins-medium text-neutral-300 text-[11px]">
                {periodIncomeCents > 0
                  ? `${expenseRatioPercent}% comprometido`
                  : periodExpenseCents > 0
                    ? '— (sem receitas)'
                    : '0% comprometido'}
              </Text>
            </View>
          </View>
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          <ScrollView
            style={{ flex: 1, minHeight: 0 }}
            className="flex-1 min-h-0"
            showsVerticalScrollIndicator={false}
            contentContainerStyle={{
              paddingBottom: isDesktop ? 40 : 120,
              maxWidth: isDesktop ? 1120 : undefined,
              width: '100%',
              alignSelf: 'center',
            }}
            refreshControl={
              <RefreshControl
                refreshing={isRefreshing}
                onRefresh={() => void fetchSummary(true)}
                tintColor="#0A0A0A"
              />
            }
          >
            {/* Segmented control: Mês / Ano */}
            <View className="flex-row bg-white border border-brand-border rounded-full p-1 mb-4">
              <Pressable
                onPress={() => setPeriod('MONTH')}
                className={
                  period === 'MONTH'
                    ? 'flex-1 bg-brand-black rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    period === 'MONTH'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins-medium text-brand-muted text-xs'
                  }
                >
                  Mês
                </Text>
              </Pressable>

              <Pressable
                onPress={() => setPeriod('YEAR')}
                className={
                  period === 'YEAR'
                    ? 'flex-1 bg-brand-black rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    period === 'YEAR'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins-medium text-brand-muted text-xs'
                  }
                >
                  Ano
                </Text>
              </Pressable>
            </View>

            {/* Period navigator */}
            <View className="flex-row items-center justify-between mb-5">
              <Pressable
                onPress={handlePreviousPeriod}
                className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center active:opacity-80"
              >
                <Ionicons name="chevron-back" size={18} color="#0A0A0A" />
              </Pressable>

              <View className="flex-row items-center gap-2">
                <Text className="font-poppins-semibold text-brand-black text-base">
                  {period === 'MONTH'
                    ? formatMonthYearPtBr(year, month)
                    : String(year)}
                </Text>
                {isLoading && summary ? (
                  <ActivityIndicator size="small" color="#0A0A0A" />
                ) : null}
              </View>

              <Pressable
                onPress={handleNextPeriod}
                className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center active:opacity-80"
              >
                <Ionicons name="chevron-forward" size={18} color="#0A0A0A" />
              </Pressable>
            </View>

            {error ? (
              <View className="mb-4 rounded-2xl bg-red-50 border border-red-200 px-4 py-3">
                <Text className="font-poppins-medium text-red-600 text-xs">
                  {error}
                </Text>
              </View>
            ) : null}

            {/* Quick access hub for Mobile (Opção A: Metas & Investimentos shortcuts) */}
            {!isDesktop ? (
              <View className="flex-row gap-3 mb-5">
                <Pressable
                  onPress={() => router.push('/(tabs)/investments')}
                  className="flex-1 bg-brand-card rounded-2xl p-3.5 border border-brand-border active:opacity-80"
                >
                  <View className="flex-row items-center justify-between mb-2">
                    <View className="w-8 h-8 rounded-xl bg-brand-black items-center justify-center">
                      <Ionicons name="trending-up-outline" size={16} color="#FFFFFF" />
                    </View>
                    <Ionicons name="chevron-forward" size={15} color="#737373" />
                  </View>
                  <Text
                    numberOfLines={1}
                    className="font-poppins-semibold text-brand-black text-xs"
                  >
                    Investimentos
                  </Text>
                  <Text
                    numberOfLines={1}
                    className="font-poppins text-brand-muted text-[11px]"
                  >
                    Carteira e CDI
                  </Text>
                </Pressable>

                <Pressable
                  onPress={() => router.push('/(tabs)/goals')}
                  className="flex-1 bg-brand-card rounded-2xl p-3.5 border border-brand-border active:opacity-80"
                >
                  <View className="flex-row items-center justify-between mb-2">
                    <View className="w-8 h-8 rounded-xl bg-brand-black items-center justify-center">
                      <Ionicons name="flag-outline" size={16} color="#FFFFFF" />
                    </View>
                    <Ionicons name="chevron-forward" size={15} color="#737373" />
                  </View>
                  <Text
                    numberOfLines={1}
                    className="font-poppins-semibold text-brand-black text-xs"
                  >
                    Metas & Compras
                  </Text>
                  <Text
                    numberOfLines={1}
                    className="font-poppins text-brand-muted text-[11px]"
                  >
                    Objetivos e listas
                  </Text>
                </Pressable>
              </View>
            ) : null}

            {isLoading && !summary ? (
              <View className="gap-4">
                <SkeletonBlock height={112} />
                <SkeletonBlock height={80} />
                <SkeletonBlock height={80} />
              </View>
            ) : (
              <FadeInView
                style={[
                  isDesktop
                    ? { flexDirection: 'row', gap: 24, alignItems: 'flex-start' }
                    : undefined,
                  isLoading && summary ? { opacity: 0.55 } : undefined,
                ]}
              >
                {/* Open invoices card (separated from balance and charts - RF16) */}
                <View
                  style={isDesktop ? { flex: 1 } : undefined}
                  className="bg-brand-card rounded-2xl p-5 border border-brand-border mb-6"
                >
                  <View className="flex-row items-center justify-between gap-3">
                    <View className="flex-1 min-w-0">
                      <Text className="font-poppins-semibold text-brand-black text-sm">
                        Faturas em aberto
                      </Text>
                      <Text
                        numberOfLines={2}
                        className="font-poppins text-brand-muted text-[11px] mt-0.5"
                      >
                        Separado do saldo até o pagamento
                      </Text>
                    </View>
                    <AnimatedCurrencyText
                      cents={totalOpenInvoicesCents}
                      numberOfLines={1}
                      style={{ flexShrink: 0 }}
                      className="font-poppins-bold text-brand-black text-sm shrink-0"
                    />
                  </View>

                  {openInvoices.length === 0 ? (
                    <Text className="font-poppins text-brand-muted text-xs mt-3">
                      Nenhuma fatura em aberto no momento.
                    </Text>
                  ) : (
                    <View className="mt-4 gap-2.5">
                      {visibleOpenInvoices.map((inv) => (
                        <Pressable
                          key={inv.invoiceId}
                          onPress={() =>
                            router.push({
                              pathname: '/modals/pay-invoice',
                              params: {
                                invoiceId: String(inv.invoiceId),
                                cardName: inv.creditCardName,
                                yearMonth: inv.yearMonth,
                                totalAmountCents: String(inv.totalAmountCents),
                                paidAmountCents: String(inv.paidAmountCents),
                                remainingAmountCents: String(
                                  inv.remainingAmountCents
                                ),
                                dueDate: inv.dueDate,
                              },
                            })
                          }
                          className="flex-row items-center justify-between bg-brand-surface rounded-xl px-3.5 py-3 border border-brand-border active:opacity-80"
                        >
                          <View className="flex-1 min-w-0 pr-3">
                            <Text
                              numberOfLines={1}
                              className="font-poppins-semibold text-brand-black text-xs"
                            >
                              {inv.creditCardName} ·{' '}
                              {formatYearMonthLabel(inv.yearMonth)}
                            </Text>
                            <Text className="font-poppins text-brand-muted text-[11px] mt-0.5">
                              {formatInvoiceStatusPtBr(inv.status)} · Vence{' '}
                              {formatShortPtBrDate(inv.dueDate)}
                            </Text>
                          </View>

                          <View className="items-end shrink-0">
                            <Text
                              numberOfLines={1}
                              className="font-poppins-semibold text-brand-black text-xs"
                            >
                              {formatCurrency(inv.remainingAmountCents)}
                            </Text>
                            <Text className="font-poppins-medium text-brand-muted text-[10px]">
                              Pagar
                            </Text>
                          </View>
                        </Pressable>
                      ))}

                      {openInvoices.length > 2 ? (
                        <Pressable
                          onPress={() => setShowAllOpenInvoices((prev) => !prev)}
                          className="pt-1 items-center active:opacity-70"
                        >
                          <Text className="font-poppins-medium text-brand-black text-xs">
                            {showAllOpenInvoices
                              ? 'Mostrar menos'
                              : `Ver todas as faturas (${openInvoices.length})`}
                          </Text>
                        </Pressable>
                      ) : null}
                    </View>
                  )}
                </View>

                {/* Recent transactions */}
                <View
                  style={isDesktop ? { flex: 1.2 } : undefined}
                  className={
                    isDesktop
                      ? 'bg-brand-card rounded-2xl p-5 border border-brand-border mb-6'
                      : undefined
                  }
                >
                <View className="flex-row items-center justify-between mb-3">
                  <Text className="font-poppins-semibold text-brand-black text-sm">
                    Últimas transações
                  </Text>
                  <Pressable
                    onPress={() => router.push('/(tabs)/transactions')}
                    className="active:opacity-70"
                  >
                    <Text className="font-poppins-medium text-brand-muted text-xs">
                      Ver todas
                    </Text>
                  </Pressable>
                </View>

                {recentTransactions.length === 0 ? (
                  <View className="bg-brand-card rounded-2xl p-5 border border-brand-border items-center">
                    <Text className="font-poppins text-brand-muted text-xs text-center">
                      Nenhuma transação registrada neste período.
                    </Text>
                  </View>
                ) : (
                  <View className="gap-3">
                    {recentTransactions.map((tx) => {
                      const isExpense = tx.type === 'EXPENSE';
                      return (
                        <Pressable
                          key={tx.id}
                          onPress={() =>
                            router.push({
                              pathname: '/modals/new-transaction',
                              params: { transactionId: String(tx.id) },
                            })
                          }
                          className="flex-row items-center bg-brand-card rounded-2xl px-4 py-3.5 border border-brand-border active:opacity-80"
                        >
                          <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
                            <Ionicons
                              name={
                                isExpense
                                  ? 'arrow-up-outline'
                                  : 'arrow-down-outline'
                              }
                              size={18}
                              color="#0A0A0A"
                            />
                          </View>

                          <View className="flex-1 pr-3">
                            <Text
                              numberOfLines={1}
                              className="font-poppins-semibold text-brand-black text-sm"
                            >
                              {tx.description}
                            </Text>
                            <Text
                              numberOfLines={1}
                              className="font-poppins text-brand-muted text-xs mt-0.5"
                            >
                              {formatShortPtBrDate(tx.date)} · {tx.categoryName}
                            </Text>
                          </View>

                          <Text className="font-poppins-semibold text-brand-black text-sm">
                            {formatCurrency(
                              isExpense ? -tx.amountCents : tx.amountCents
                            )}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                )}
                </View>
              </FadeInView>
            )}
          </ScrollView>
        </View>
      </View>
    </SafeAreaView>
  );
}
