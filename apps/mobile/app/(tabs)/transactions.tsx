import { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Modal,
  Pressable,
  RefreshControl,
  SafeAreaView,
  Text,
  View,
} from 'react-native';
import { Link, useFocusEffect, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  formatCurrency,
  formatMonthYearPtBr,
  formatShortPtBrDate,
  type TransactionResponse,
  type TransactionType,
} from '@financas/shared';
import { TransactionRow } from '../../components/TransactionRow';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { analyticsApi, transactionsApi } from '../../services/api';
import { emitDataChanged, useDataRefresh } from '../../services/data-events';

type TypeFilter = 'ALL' | TransactionType;

export default function TransactionsScreen() {
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [typeFilter, setTypeFilter] = useState<TypeFilter>('ALL');

  const [transactions, setTransactions] = useState<TransactionResponse[]>([]);
  const [monthIncomeCents, setMonthIncomeCents] = useState(0);
  const [monthExpenseCents, setMonthExpenseCents] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [selectedTransaction, setSelectedTransaction] =
    useState<TransactionResponse | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const fetchTransactions = useCallback(
    async (refreshing = false) => {
      if (refreshing) {
        setIsRefreshing(true);
      } else {
        setIsLoading(true);
      }
      setLoadError(null);
      try {
        const [list, balance] = await Promise.all([
          transactionsApi.list({
            year,
            month,
            type: typeFilter === 'ALL' ? undefined : typeFilter,
          }),
          analyticsApi.getBalance({
            period: 'MONTH',
            year,
            month,
          }),
        ]);
        setTransactions(list);
        setMonthIncomeCents(balance.totalIncomeCents);
        setMonthExpenseCents(balance.totalExpenseCents);
      } catch (err) {
        setLoadError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar as transações.'
        );
      } finally {
        setIsLoading(false);
        setIsRefreshing(false);
      }
    },
    [year, month, typeFilter]
  );

  useFocusEffect(
    useCallback(() => {
      void fetchTransactions(false);
    }, [fetchTransactions])
  );

  useDataRefresh(() => {
    void fetchTransactions(false);
  });

  function handlePreviousMonth() {
    if (month === 1) {
      setMonth(12);
      setYear((prev) => prev - 1);
    } else {
      setMonth((prev) => prev - 1);
    }
  }

  function handleNextMonth() {
    if (month === 12) {
      setMonth(1);
      setYear((prev) => prev + 1);
    } else {
      setMonth((prev) => prev + 1);
    }
  }

  function handleEdit(transaction: TransactionResponse) {
    setSelectedTransaction(null);
    router.push({
      pathname: '/modals/new-transaction',
      params: { transactionId: String(transaction.id) },
    });
  }

  async function handleDelete() {
    if (!selectedTransaction) {
      return;
    }
    setIsDeleting(true);
    setDeleteError(null);
    try {
      await transactionsApi.delete(selectedTransaction.id);
      setTransactions((prev) =>
        prev.filter((item) => item.id !== selectedTransaction.id)
      );
      setSelectedTransaction(null);
      emitDataChanged();
      void fetchTransactions(false);
    } catch (err) {
      setDeleteError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível excluir a transação.'
      );
    } finally {
      setIsDeleting(false);
    }
  }

  const totalIncomeCents = monthIncomeCents;
  const totalExpenseCents = monthExpenseCents;

  // Paid credit card invoices count toward monthExpenseCents (RN03)
  const listedAccountExpenseCents = transactions
    .filter((t) => t.type === 'EXPENSE')
    .reduce((acc, t) => acc + t.amountCents, 0);
  const paidInvoicesCents =
    typeFilter !== 'INCOME'
      ? Math.max(0, totalExpenseCents - listedAccountExpenseCents)
      : 0;

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <Text className="font-poppins-bold text-white text-2xl">
              Transações
            </Text>
            {!isDesktop ? (
              <Link href="/modals/new-transaction" asChild>
                <Pressable className="bg-white rounded-full px-4 py-2 active:opacity-80">
                  <Text className="font-poppins-semibold text-brand-black text-xs">
                    + Nova
                  </Text>
                </Pressable>
              </Link>
            ) : null}
          </View>

          <View className="flex-row items-center justify-between mt-5">
            <Pressable
              onPress={handlePreviousMonth}
              className="w-9 h-9 rounded-full bg-neutral-900 items-center justify-center"
            >
              <Ionicons name="chevron-back" size={18} color="#FFFFFF" />
            </Pressable>

            <Text className="font-poppins-semibold text-white text-base">
              {formatMonthYearPtBr(year, month)}
            </Text>

            <Pressable
              onPress={handleNextMonth}
              className="w-9 h-9 rounded-full bg-neutral-900 items-center justify-center"
            >
              <Ionicons name="chevron-forward" size={18} color="#FFFFFF" />
            </Pressable>
          </View>

          <View className="flex-row items-center justify-between mt-5">
            <View className="flex-1 pr-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Receitas no mês
              </Text>
              <Text className="font-poppins-bold text-white text-lg mt-0.5">
                {formatCurrency(totalIncomeCents)}
              </Text>
            </View>
            <View className="w-px h-8 bg-neutral-700" />
            <View className="flex-1 pl-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Despesas no mês
              </Text>
              <Text className="font-poppins-bold text-white text-lg mt-0.5">
                {formatCurrency(-totalExpenseCents)}
              </Text>
            </View>
          </View>
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          <View
            style={{
              flex: 1,
              minHeight: 0,
              width: '100%',
              maxWidth: isDesktop ? 1120 : undefined,
              alignSelf: 'center',
              flexDirection: isDesktop ? 'row' : 'column',
              gap: isDesktop ? 24 : 0,
            }}
          >
          <View style={isDesktop ? { width: 300 } : undefined}>
          <View className="flex-row bg-white rounded-full p-1 border border-brand-border mb-5">
            {(
              [
                { key: 'ALL', label: 'Todas' },
                { key: 'EXPENSE', label: 'Despesas' },
                { key: 'INCOME', label: 'Receitas' },
              ] as const
            ).map((tab) => {
              const active = typeFilter === tab.key;
              return (
                <Pressable
                  key={tab.key}
                  onPress={() => setTypeFilter(tab.key)}
                  className={
                    active
                      ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                      : 'flex-1 rounded-full py-2 items-center'
                  }
                >
                  <Text
                    className={
                      active
                        ? 'font-poppins-semibold text-white text-xs'
                        : 'font-poppins text-brand-muted text-xs'
                    }
                  >
                    {tab.label}
                  </Text>
                </Pressable>
              );
            })}
          </View>

          {isDesktop ? (
            <View className="bg-brand-card rounded-2xl p-5 border border-brand-border gap-3">
              <Text className="font-poppins-semibold text-brand-black text-sm">
                Resumo de {formatMonthYearPtBr(year, month)}
              </Text>
              <View className="flex-row items-center justify-between">
                <Text className="font-poppins text-brand-muted text-xs">
                  Receitas
                </Text>
                <Text className="font-poppins-semibold text-brand-black text-xs">
                  {formatCurrency(totalIncomeCents)}
                </Text>
              </View>
              <View className="flex-row items-center justify-between">
                <Text className="font-poppins text-brand-muted text-xs">
                  Despesas
                </Text>
                <Text className="font-poppins-semibold text-brand-black text-xs">
                  {formatCurrency(-totalExpenseCents)}
                </Text>
              </View>
              <View className="pt-2 border-t border-brand-border flex-row items-center justify-between">
                <Text className="font-poppins-medium text-brand-black text-xs">
                  Saldo do mês
                </Text>
                <Text className="font-poppins-bold text-brand-black text-sm">
                  {formatCurrency(totalIncomeCents - totalExpenseCents)}
                </Text>
              </View>
            </View>
          ) : null}
          </View>

          <View style={{ flex: 1, minHeight: 0 }}>
          {isLoading && transactions.length === 0 ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : loadError ? (
            <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
              <Text className="font-poppins text-brand-black text-sm mb-3">
                {loadError}
              </Text>
              <Pressable
                onPress={() => void fetchTransactions(false)}
                className="self-start bg-brand-black rounded-full px-4 py-2"
              >
                <Text className="font-poppins-medium text-white text-xs">
                  Tentar novamente
                </Text>
              </Pressable>
            </View>
          ) : (
            <FlatList
              style={{ flex: 1, minHeight: 0, opacity: isLoading ? 0.55 : 1 }}
              className="flex-1 min-h-0"
              data={transactions}
              keyExtractor={(item) => String(item.id)}
              ItemSeparatorComponent={() => <View className="h-3" />}
              contentContainerStyle={{ paddingBottom: isDesktop ? 40 : 120 }}
              refreshControl={
                <RefreshControl
                  refreshing={isRefreshing}
                  onRefresh={() => void fetchTransactions(true)}
                  tintColor="#0A0A0A"
                />
              }
              ListHeaderComponent={
                paidInvoicesCents > 0 ? (
                  <Pressable
                    onPress={() => router.push('/(tabs)/cards')}
                    className="flex-row items-center bg-brand-card rounded-2xl px-4 py-3.5 border border-brand-border mb-3 active:opacity-80"
                  >
                    <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
                      <Ionicons name="card-outline" size={18} color="#0A0A0A" />
                    </View>
                    <View className="flex-1 pr-3">
                      <Text
                        numberOfLines={1}
                        className="font-poppins-semibold text-brand-black text-sm"
                      >
                        Pagamentos de fatura
                      </Text>
                      <Text
                        numberOfLines={1}
                        className="font-poppins text-brand-muted text-xs mt-0.5"
                      >
                        Incluído nas despesas do mês · Ver cartões
                      </Text>
                    </View>
                    <Text className="font-poppins-semibold text-brand-black text-sm">
                      {formatCurrency(-paidInvoicesCents)}
                    </Text>
                  </Pressable>
                ) : undefined
              }
              ListEmptyComponent={
                <View className="bg-brand-card rounded-2xl p-6 border border-brand-border items-center">
                  <Text className="font-poppins-semibold text-brand-black text-sm">
                    Nenhuma transação encontrada
                  </Text>
                  <Text className="font-poppins text-brand-muted text-xs text-center mt-1">
                    {isDesktop
                      ? 'Clique em "Nova transação" na barra lateral para registrar sua primeira receita ou despesa neste mês.'
                      : 'Toque em "+ Nova" para registrar sua primeira receita ou despesa neste mês.'}
                  </Text>
                </View>
              }
              renderItem={({ item }) => (
                <TransactionRow
                  transaction={item}
                  onPress={(tx) => {
                    setDeleteError(null);
                    setSelectedTransaction(tx);
                  }}
                />
              )}
            />
          )}
          </View>
          </View>
        </View>
      </View>

      <Modal
        visible={selectedTransaction !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isDeleting) {
            setSelectedTransaction(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          {selectedTransaction ? (
            <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
              <Text className="font-poppins-semibold text-brand-black text-lg">
                {selectedTransaction.description}
              </Text>
              <Text className="font-poppins text-brand-muted text-xs mt-1">
                {formatShortPtBrDate(selectedTransaction.date)} ·{' '}
                {selectedTransaction.categoryName} ·{' '}
                {selectedTransaction.accountName}
              </Text>
              <Text className="font-poppins-bold text-brand-black text-2xl mt-3 mb-5">
                {formatCurrency(
                  selectedTransaction.type === 'EXPENSE'
                    ? -selectedTransaction.amountCents
                    : selectedTransaction.amountCents
                )}
              </Text>

              {deleteError ? (
                <Text className="font-poppins text-red-600 text-xs mb-4">
                  {deleteError}
                </Text>
              ) : null}

              <Pressable
                onPress={() => handleEdit(selectedTransaction)}
                disabled={isDeleting}
                className="bg-brand-black rounded-full py-3.5 items-center mb-3"
              >
                <Text className="font-poppins-semibold text-white text-sm">
                  Editar transação
                </Text>
              </Pressable>

              <Pressable
                onPress={() => void handleDelete()}
                disabled={isDeleting}
                className="bg-brand-surface border border-brand-border rounded-full py-3.5 items-center mb-3"
              >
                {isDeleting ? (
                  <ActivityIndicator color="#0A0A0A" />
                ) : (
                  <Text className="font-poppins-medium text-brand-black text-sm">
                    Excluir transação
                  </Text>
                )}
              </Pressable>

              <Pressable
                onPress={() => setSelectedTransaction(null)}
                disabled={isDeleting}
                className="py-2.5 items-center"
              >
                <Text className="font-poppins text-brand-muted text-sm">
                  Cancelar
                </Text>
              </Pressable>
            </View>
          ) : null}
        </View>
      </Modal>
    </SafeAreaView>
  );
}
