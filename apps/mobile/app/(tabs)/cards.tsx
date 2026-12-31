import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  CREDIT_CARD_BANKS,
  extractDigitsToCents,
  formatCurrency,
  formatInvoiceStatusPtBr,
  formatMonthYearPtBr,
  formatShortPtBrDate,
  isValidIsoDate,
  toYearMonth,
  validateCreditCardForm,
  type AccountResponse,
  type CreditCardBankCode,
  type CreditCardFormErrors,
  type CreditCardResponse,
  type InvoiceDetailResponse,
  type InvoiceItemResponse,
  type InvoicePaymentResponse,
} from '@financas/shared';
import {
  AnimatedCurrencyText,
  AnimatedProgressBar,
  FadeInView,
  SkeletonBlock,
} from '../../components/AnimatedUi';
import { BankBadge } from '../../components/BankBadge';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { DateField } from '../../components/DateField';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { accountsApi, creditCardsApi } from '../../services/api';

export default function CardsScreen() {
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);

  const [cards, setCards] = useState<CreditCardResponse[]>([]);
  const [selectedCardId, setSelectedCardId] = useState<number | null>(null);
  const [invoice, setInvoice] = useState<InvoiceDetailResponse | null>(null);
  const [invoicePayments, setInvoicePayments] = useState<
    InvoicePaymentResponse[]
  >([]);

  const [isLoadingCards, setIsLoadingCards] = useState(true);
  const [isLoadingInvoice, setIsLoadingInvoice] = useState(false);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [screenError, setScreenError] = useState<string | null>(null);

  // Create / Edit Card modal state
  const [cardModalOpen, setCardModalOpen] = useState(false);
  const [editingCard, setEditingCard] = useState<CreditCardResponse | null>(null);
  const [cardName, setCardName] = useState('');
  const [cardBankCode, setCardBankCode] = useState<CreditCardBankCode>('OTHER');
  const [cardLimitCents, setCardLimitCents] = useState(0);
  const [closingDayText, setClosingDayText] = useState('10');
  const [dueDayText, setDueDayText] = useState('17');
  const [cardFormErrors, setCardFormErrors] = useState<CreditCardFormErrors>({});
  const [cardModalError, setCardModalError] = useState<string | null>(null);
  const [isSavingCard, setIsSavingCard] = useState(false);

  // Invoice item action modal
  const [selectedItem, setSelectedItem] = useState<InvoiceItemResponse | null>(null);
  const [itemError, setItemError] = useState<string | null>(null);
  const [deletingAction, setDeletingAction] = useState<
    'purchase' | 'installment' | null
  >(null);
  const [pendingDeleteMode, setPendingDeleteMode] = useState<
    'purchase' | 'installment' | null
  >(null);

  // Edit invoice modal
  const [editInvoiceModalOpen, setEditInvoiceModalOpen] = useState(false);
  const [editInvoiceTotalCents, setEditInvoiceTotalCents] = useState(0);
  const [editInvoiceClosingDate, setEditInvoiceClosingDate] = useState('');
  const [editInvoiceDueDate, setEditInvoiceDueDate] = useState('');
  const [editInvoiceError, setEditInvoiceError] = useState<string | null>(null);
  const [isSavingInvoice, setIsSavingInvoice] = useState(false);

  // Edit / Delete payment modal
  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [selectedPayment, setSelectedPayment] =
    useState<InvoicePaymentResponse | null>(null);
  const [editPaymentAccountId, setEditPaymentAccountId] = useState<number | null>(null);
  const [editPaymentAmountCents, setEditPaymentAmountCents] = useState(0);
  const [editPaymentDate, setEditPaymentDate] = useState('');
  const [editPaymentError, setEditPaymentError] = useState<string | null>(null);
  const [paymentAction, setPaymentAction] = useState<'save' | 'delete' | null>(null);

  const selectedCard = cards.find((c) => c.id === selectedCardId) ?? null;
  const usedLimitPercent =
    selectedCard && selectedCard.limitCents > 0
      ? Math.min(
          100,
          Math.max(
            0,
            Math.round((selectedCard.usedLimitCents / selectedCard.limitCents) * 100)
          )
        )
      : 0;

  const fetchCards = useCallback(async () => {
    setIsLoadingCards(true);
    setScreenError(null);
    try {
      const list = await creditCardsApi.list(false);
      setCards(list);
      setSelectedCardId((prev) => {
        if (prev !== null && list.some((c) => c.id === prev)) {
          return prev;
        }
        return list.length > 0 ? list[0].id : null;
      });
    } catch (err) {
      setScreenError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível carregar os cartões.'
      );
    } finally {
      setIsLoadingCards(false);
    }
  }, []);

  const fetchInvoice = useCallback(
    async (cardId: number, refreshing = false) => {
      if (refreshing) {
        setIsRefreshing(true);
      } else {
        setIsLoadingInvoice(true);
      }
      setScreenError(null);
      try {
        const data = await creditCardsApi.getInvoice(
          cardId,
          toYearMonth(year, month)
        );
        setInvoice(data);
        if (data.invoiceId !== null) {
          const payments = await creditCardsApi.listInvoicePayments(
            data.invoiceId
          );
          setInvoicePayments(payments);
        } else {
          setInvoicePayments([]);
        }
      } catch (err) {
        setScreenError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar a fatura.'
        );
      } finally {
        setIsLoadingInvoice(false);
        setIsRefreshing(false);
      }
    },
    [year, month]
  );

  useFocusEffect(
    useCallback(() => {
      void fetchCards();
      if (selectedCardId !== null) {
        void fetchInvoice(selectedCardId, false);
      }
    }, [fetchCards, fetchInvoice, selectedCardId])
  );

  useEffect(() => {
    if (selectedCardId !== null) {
      void fetchInvoice(selectedCardId, false);
    } else {
      setInvoice(null);
      setInvoicePayments([]);
    }
  }, [selectedCardId, fetchInvoice]);

  function openCreateCardModal() {
    setEditingCard(null);
    setCardName('');
    setCardBankCode('OTHER');
    setCardLimitCents(0);
    setClosingDayText('10');
    setDueDayText('17');
    setCardFormErrors({});
    setCardModalError(null);
    setCardModalOpen(true);
  }

  function openEditCardModal(card: CreditCardResponse) {
    setEditingCard(card);
    setCardName(card.name);
    const matchedBank = CREDIT_CARD_BANKS.find(
      (b) => b.code === (card.bankCode ?? 'OTHER').toUpperCase()
    );
    setCardBankCode(matchedBank ? matchedBank.code : 'OTHER');
    setCardLimitCents(card.limitCents);
    setClosingDayText(String(card.closingDay));
    setDueDayText(String(card.dueDay));
    setCardFormErrors({});
    setCardModalError(null);
    setCardModalOpen(true);
  }

  async function handleSaveCard() {
    setCardModalError(null);
    const closingDay = Number.parseInt(closingDayText, 10);
    const dueDay = Number.parseInt(dueDayText, 10);

    const errors = validateCreditCardForm({
      name: cardName,
      limitCents: cardLimitCents,
      closingDay: Number.isNaN(closingDay) ? 0 : closingDay,
      dueDay: Number.isNaN(dueDay) ? 0 : dueDay,
    });
    setCardFormErrors(errors);

    if (Object.keys(errors).length > 0) {
      return;
    }

    setIsSavingCard(true);
    try {
      const payload = {
        name: cardName.trim(),
        bankCode: cardBankCode,
        limitCents: cardLimitCents,
        closingDay,
        dueDay,
      };
      if (editingCard) {
        const updated = await creditCardsApi.update(editingCard.id, payload);
        setCards((prev) =>
          prev.map((item) => (item.id === updated.id ? updated : item))
        );
      } else {
        const created = await creditCardsApi.create(payload);
        setCards((prev) => [...prev, created]);
        setSelectedCardId(created.id);
      }
      setCardModalOpen(false);
    } catch (err) {
      setCardModalError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível salvar o cartão.'
      );
    } finally {
      setIsSavingCard(false);
    }
  }

  async function handleArchiveCard(card: CreditCardResponse) {
    setScreenError(null);
    try {
      await creditCardsApi.archive(card.id);
      const remaining = cards.filter((item) => item.id !== card.id);
      setCards(remaining);
      setSelectedCardId(remaining.length > 0 ? remaining[0].id : null);
    } catch (err) {
      setScreenError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível arquivar o cartão.'
      );
    }
  }

  function handleEditPurchase() {
    if (!selectedItem || selectedCardId === null) {
      return;
    }
    const targetPurchaseId = selectedItem.purchaseId;
    setSelectedItem(null);
    router.push({
      pathname: '/modals/new-transaction',
      params: {
        mode: 'card',
        cardId: String(selectedCardId),
        purchaseId: String(targetPurchaseId),
      },
    });
  }

  async function handleDeleteSingleInstallment() {
    if (!selectedItem || selectedCardId === null) {
      return;
    }
    setDeletingAction('installment');
    setItemError(null);
    try {
      await creditCardsApi.deleteInstallment(
        selectedCardId,
        selectedItem.purchaseId,
        selectedItem.installmentId
      );
      setSelectedItem(null);
      await Promise.all([fetchCards(), fetchInvoice(selectedCardId, false)]);
    } catch (err) {
      setItemError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível excluir a parcela.'
      );
    } finally {
      setDeletingAction(null);
    }
  }

  async function handleDeletePurchase() {
    if (!selectedItem || selectedCardId === null) {
      return;
    }
    setDeletingAction('purchase');
    setItemError(null);
    try {
      await creditCardsApi.deletePurchase(selectedCardId, selectedItem.purchaseId);
      setSelectedItem(null);
      await Promise.all([fetchCards(), fetchInvoice(selectedCardId, false)]);
    } catch (err) {
      setItemError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível excluir a compra.'
      );
    } finally {
      setDeletingAction(null);
    }
  }

  function openEditInvoiceModal() {
    if (!invoice) {
      return;
    }
    setEditInvoiceTotalCents(invoice.totalAmountCents);
    setEditInvoiceClosingDate(invoice.closingDate);
    setEditInvoiceDueDate(invoice.dueDate);
    setEditInvoiceError(null);
    setEditInvoiceModalOpen(true);
  }

  async function handleSaveInvoice() {
    if (!invoice || selectedCardId === null) {
      return;
    }
    setEditInvoiceError(null);

    if (!isValidIsoDate(editInvoiceClosingDate)) {
      setEditInvoiceError('Informe uma data de fechamento válida.');
      return;
    }
    if (!isValidIsoDate(editInvoiceDueDate)) {
      setEditInvoiceError('Informe uma data de vencimento válida.');
      return;
    }
    if (editInvoiceTotalCents < invoice.paidAmountCents) {
      setEditInvoiceError(
        'O valor total da fatura não pode ser menor que o valor já pago.'
      );
      return;
    }

    setIsSavingInvoice(true);
    try {
      await creditCardsApi.updateInvoice(selectedCardId, invoice.yearMonth, {
        closingDate: editInvoiceClosingDate,
        dueDate: editInvoiceDueDate,
        totalAmountCents: editInvoiceTotalCents,
      });
      setEditInvoiceModalOpen(false);
      await Promise.all([fetchCards(), fetchInvoice(selectedCardId, false)]);
    } catch (err) {
      setEditInvoiceError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível atualizar a fatura.'
      );
    } finally {
      setIsSavingInvoice(false);
    }
  }

  async function openPaymentModal(payment: InvoicePaymentResponse) {
    setSelectedPayment(payment);
    setEditPaymentAccountId(payment.accountId);
    setEditPaymentAmountCents(payment.amountCents);
    setEditPaymentDate(payment.paymentDate);
    setEditPaymentError(null);
    if (accounts.length === 0) {
      try {
        const list = await accountsApi.list(false);
        setAccounts(list);
      } catch {
        // Keep current account selectable even if list fails
      }
    }
  }

  async function handleSavePayment() {
    if (!selectedPayment || selectedCardId === null || editPaymentAccountId === null) {
      return;
    }
    setEditPaymentError(null);
    if (!isValidIsoDate(editPaymentDate)) {
      setEditPaymentError('Informe uma data de pagamento válida.');
      return;
    }
    if (editPaymentAmountCents <= 0) {
      setEditPaymentError('Informe um valor de pagamento maior que zero.');
      return;
    }

    setPaymentAction('save');
    try {
      await creditCardsApi.updateInvoicePayment(
        selectedPayment.invoiceId,
        selectedPayment.id,
        {
          accountId: editPaymentAccountId,
          amountCents: editPaymentAmountCents,
          paymentDate: editPaymentDate,
        }
      );
      setSelectedPayment(null);
      await Promise.all([fetchCards(), fetchInvoice(selectedCardId, false)]);
    } catch (err) {
      setEditPaymentError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível atualizar o pagamento.'
      );
    } finally {
      setPaymentAction(null);
    }
  }

  async function handleDeletePayment() {
    if (!selectedPayment || selectedCardId === null) {
      return;
    }
    setEditPaymentError(null);
    setPaymentAction('delete');
    try {
      await creditCardsApi.deleteInvoicePayment(
        selectedPayment.invoiceId,
        selectedPayment.id
      );
      setSelectedPayment(null);
      await Promise.all([fetchCards(), fetchInvoice(selectedCardId, false)]);
    } catch (err) {
      setEditPaymentError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível excluir o pagamento.'
      );
    } finally {
      setPaymentAction(null);
    }
  }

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

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <Text className="font-poppins-bold text-white text-2xl">
              Cartões
            </Text>
            <Pressable
              onPress={openCreateCardModal}
              className="bg-white rounded-full px-4 py-2 active:opacity-80"
            >
              <Text className="font-poppins-semibold text-brand-black text-xs">
                + Novo cartão
              </Text>
            </Pressable>
          </View>

          {cards.length > 0 ? (
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              className="mt-5"
              contentContainerClassName="gap-2"
            >
              {cards.map((card) => {
                const active = card.id === selectedCardId;
                return (
                  <Pressable
                    key={card.id}
                    onPress={() => setSelectedCardId(card.id)}
                    className={
                      active
                        ? 'bg-white rounded-full pl-2 pr-4 py-1.5 flex-row items-center gap-2'
                        : 'bg-neutral-900 border border-neutral-700 rounded-full pl-2 pr-4 py-1.5 flex-row items-center gap-2'
                    }
                  >
                    <BankBadge
                      bankCode={card.bankCode}
                      size="sm"
                      inverted={!active}
                    />
                    <Text
                      className={
                        active
                          ? 'font-poppins-semibold text-brand-black text-xs'
                          : 'font-poppins text-neutral-300 text-xs'
                      }
                    >
                      {card.name}
                    </Text>
                  </Pressable>
                );
              })}
            </ScrollView>
          ) : null}

          {selectedCard ? (
            <View className="mt-5 bg-neutral-900 rounded-2xl p-4 border border-neutral-800">
              <View className="flex-row items-center justify-between">
                <View className="flex-row items-center flex-1 pr-3">
                  <BankBadge bankCode={selectedCard.bankCode} size="md" />
                  <View className="flex-1 ml-3">
                    <Text
                      numberOfLines={1}
                      className="font-poppins-semibold text-white text-base"
                    >
                      {selectedCard.name}
                    </Text>
                    <Text className="font-poppins text-neutral-400 text-xs mt-0.5">
                      Fecha dia {selectedCard.closingDay} · Vence dia{' '}
                      {selectedCard.dueDay}
                    </Text>
                  </View>
                </View>

                <View className="flex-row gap-2">
                  <Pressable
                    onPress={() => openEditCardModal(selectedCard)}
                    className="w-9 h-9 rounded-full bg-neutral-800 items-center justify-center"
                  >
                    <Ionicons name="pencil-outline" size={16} color="#FFFFFF" />
                  </Pressable>
                  <Pressable
                    onPress={() => void handleArchiveCard(selectedCard)}
                    className="w-9 h-9 rounded-full bg-neutral-800 items-center justify-center"
                  >
                    <Ionicons name="archive-outline" size={16} color="#FFFFFF" />
                  </Pressable>
                </View>
              </View>

              <View className="mt-4 pt-3.5 border-t border-neutral-800">
                <View className="flex-row items-end justify-between">
                  <View>
                    <Text className="font-poppins text-neutral-400 text-[11px]">
                      Limite disponível
                    </Text>
                    <AnimatedCurrencyText
                      cents={selectedCard.remainingLimitCents}
                      className="font-poppins-bold text-white text-lg mt-0.5"
                    />
                  </View>

                  <View className="items-end">
                    {selectedCard.remainingLimitCents < 0 ? (
                      <View className="bg-white rounded-full px-2.5 py-0.5 mb-1">
                        <Text className="font-poppins-semibold text-brand-black text-[10px]">
                          Limite excedido
                        </Text>
                      </View>
                    ) : null}
                    <Text className="font-poppins text-neutral-400 text-[11px]">
                      Usado {formatCurrency(selectedCard.usedLimitCents)} de{' '}
                      {formatCurrency(selectedCard.limitCents)}
                    </Text>
                  </View>
                </View>

                <View className="mt-2.5">
                  <AnimatedProgressBar
                    percent={usedLimitPercent}
                    trackHeight={8}
                    trackColor="#262626"
                    fillColor="#FFFFFF"
                  />
                </View>
              </View>

              <Pressable
                onPress={() =>
                  router.push({
                    pathname: '/modals/new-transaction',
                    params: {
                      mode: 'card',
                      cardId: String(selectedCard.id),
                    },
                  })
                }
                className="mt-4 bg-white rounded-full py-2.5 items-center active:opacity-80"
              >
                <Text className="font-poppins-semibold text-brand-black text-xs">
                  + Lançar compra neste cartão
                </Text>
              </Pressable>
            </View>
          ) : null}
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          {isLoadingCards ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : cards.length === 0 ? (
            <View className="bg-brand-card rounded-2xl p-6 border border-brand-border items-center">
              <Text className="font-poppins-semibold text-brand-black text-base">
                Nenhum cartão cadastrado
              </Text>
              <Text className="font-poppins text-brand-muted text-xs text-center mt-1 mb-5">
                Cadastre seus cartões de crédito para acompanhar compras
                parceladas e faturas mensais.
              </Text>
              <Pressable
                onPress={openCreateCardModal}
                className="bg-brand-black rounded-full px-6 py-3"
              >
                <Text className="font-poppins-semibold text-white text-sm">
                  Cadastrar primeiro cartão
                </Text>
              </Pressable>
            </View>
          ) : (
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
                  onRefresh={() => {
                    if (selectedCardId !== null) {
                      void Promise.all([
                        fetchCards(),
                        fetchInvoice(selectedCardId, true),
                      ]);
                    }
                  }}
                  tintColor="#0A0A0A"
                />
              }
            >
              {screenError ? (
                <View className="mb-4 rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                  <Text className="font-poppins-medium text-brand-black text-xs">
                    {screenError}
                  </Text>
                </View>
              ) : null}

              <View className="flex-row items-center justify-between mb-4">
                <Pressable
                  onPress={handlePreviousMonth}
                  className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center"
                >
                  <Ionicons name="chevron-back" size={18} color="#0A0A0A" />
                </Pressable>

                <Text className="font-poppins-semibold text-brand-black text-base">
                  Fatura · {formatMonthYearPtBr(year, month)}
                </Text>

                <Pressable
                  onPress={handleNextMonth}
                  className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center"
                >
                  <Ionicons name="chevron-forward" size={18} color="#0A0A0A" />
                </Pressable>
              </View>

              {isLoadingInvoice || !invoice ? (
                <View className="gap-4">
                  <SkeletonBlock height={176} />
                  <SkeletonBlock height={64} />
                  <SkeletonBlock height={64} />
                </View>
              ) : (
                <FadeInView
                  style={
                    isDesktop
                      ? { flexDirection: 'row', gap: 24, alignItems: 'flex-start' }
                      : undefined
                  }
                >
                  <View
                    style={isDesktop ? { flex: 0.9 } : undefined}
                    className="bg-brand-card rounded-2xl p-5 border border-brand-border mb-5"
                  >
                    <View className="flex-row items-center justify-between">
                      <Text className="font-poppins text-brand-muted text-xs">
                        Total da fatura
                      </Text>
                      <View className="flex-row items-center gap-2">
                        <View className="bg-brand-surface border border-brand-border rounded-full px-3 py-1">
                          <Text className="font-poppins-medium text-brand-black text-xs">
                            {formatInvoiceStatusPtBr(invoice.status)}
                          </Text>
                        </View>
                        <Pressable
                          onPress={openEditInvoiceModal}
                          className="w-8 h-8 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                        >
                          <Ionicons
                            name="pencil-outline"
                            size={14}
                            color="#0A0A0A"
                          />
                        </Pressable>
                      </View>
                    </View>

                    <AnimatedCurrencyText
                      cents={invoice.totalAmountCents}
                      className="font-poppins-bold text-brand-black text-3xl mt-1"
                    />

                    <Text className="font-poppins text-brand-muted text-xs mt-1">
                      Fecha em {formatShortPtBrDate(invoice.closingDate)} · Vence
                      em {formatShortPtBrDate(invoice.dueDate)}
                    </Text>

                    <View className="flex-row items-center justify-between mt-4 pt-4 border-t border-brand-border">
                      <View>
                        <Text className="font-poppins text-brand-muted text-xs">
                          Já pago
                        </Text>
                        <Text className="font-poppins-semibold text-brand-black text-sm mt-0.5">
                          {formatCurrency(invoice.paidAmountCents)}
                        </Text>
                      </View>
                      <View className="items-end">
                        <Text className="font-poppins text-brand-muted text-xs">
                          Restante
                        </Text>
                        <Text className="font-poppins-semibold text-brand-black text-sm mt-0.5">
                          {formatCurrency(invoice.remainingAmountCents)}
                        </Text>
                      </View>
                    </View>

                    {invoice.invoiceId !== null &&
                    invoice.remainingAmountCents > 0 ? (
                      <Pressable
                        onPress={() =>
                          router.push({
                            pathname: '/modals/pay-invoice',
                            params: {
                              invoiceId: String(invoice.invoiceId),
                              cardName: invoice.creditCardName,
                              yearMonth: invoice.yearMonth,
                              totalAmountCents: String(
                                invoice.totalAmountCents
                              ),
                              paidAmountCents: String(invoice.paidAmountCents),
                              remainingAmountCents: String(
                                invoice.remainingAmountCents
                              ),
                              dueDate: invoice.dueDate,
                            },
                          })
                        }
                        className="mt-4 bg-brand-black rounded-full py-3 items-center active:opacity-80"
                      >
                        <Text className="font-poppins-semibold text-white text-xs">
                          {invoice.status === 'PARTIAL'
                            ? 'Pagar restante da fatura'
                            : 'Pagar fatura'}
                        </Text>
                      </Pressable>
                    ) : null}
                  </View>

                  <View style={isDesktop ? { flex: 1.1 } : undefined}>
                  <Text className="font-poppins-semibold text-brand-black text-sm mb-3">
                    Lançamentos da fatura
                  </Text>

                  {invoice.items.length === 0 ? (
                    <View className="bg-brand-card rounded-2xl p-5 border border-brand-border items-center">
                      <Text className="font-poppins text-brand-muted text-xs text-center">
                        Nenhuma compra lançada nesta fatura.
                      </Text>
                    </View>
                  ) : (
                    <View className="gap-3">
                      {invoice.items.map((item) => (
                        <Pressable
                          key={item.installmentId}
                          onPress={() => {
                            setItemError(null);
                            setSelectedItem(item);
                          }}
                          className="flex-row items-center bg-brand-card rounded-2xl px-4 py-3.5 border border-brand-border active:opacity-80"
                        >
                          <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
                            <Ionicons
                              name={
                                item.amountCents < 0
                                  ? 'return-down-back-outline'
                                  : 'card-outline'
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
                              {item.description}
                            </Text>
                            <Text
                              numberOfLines={1}
                              className="font-poppins text-brand-muted text-xs mt-0.5"
                            >
                              {formatShortPtBrDate(item.purchaseDate)} ·{' '}
                              {item.categoryName} · Parcela{' '}
                              {item.installmentNumber}/{item.installmentCount}
                            </Text>
                          </View>

                          <Text className="font-poppins-semibold text-brand-black text-sm">
                            {item.amountCents < 0
                              ? `+ ${formatCurrency(-item.amountCents)}`
                              : formatCurrency(-item.amountCents)}
                          </Text>
                        </Pressable>
                      ))}
                    </View>
                  )}

                  {invoicePayments.length > 0 ? (
                    <View className="mt-6">
                      <Text className="font-poppins-semibold text-brand-black text-sm mb-3">
                        Pagamentos registrados
                      </Text>
                      <View className="gap-3">
                        {invoicePayments.map((payment) => (
                          <Pressable
                            key={payment.id}
                            onPress={() => void openPaymentModal(payment)}
                            className="flex-row items-center bg-brand-card rounded-2xl px-4 py-3.5 border border-brand-border active:opacity-80"
                          >
                            <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
                              <Ionicons
                                name="checkmark-done-outline"
                                size={18}
                                color="#0A0A0A"
                              />
                            </View>
                            <View className="flex-1 pr-3">
                              <Text
                                numberOfLines={1}
                                className="font-poppins-semibold text-brand-black text-sm"
                              >
                                {payment.accountName}
                              </Text>
                              <Text
                                numberOfLines={1}
                                className="font-poppins text-brand-muted text-xs mt-0.5"
                              >
                                Pago em {formatShortPtBrDate(payment.paymentDate)} · Toque para editar
                              </Text>
                            </View>
                            <Text className="font-poppins-semibold text-brand-black text-sm">
                              {formatCurrency(payment.amountCents)}
                            </Text>
                          </Pressable>
                        ))}
                      </View>
                    </View>
                  ) : null}
                  </View>
                </FadeInView>
              )}
            </ScrollView>
          )}
        </View>
      </View>

      {/* Modal Criar / Editar Cartão */}
      <Modal
        visible={cardModalOpen}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingCard) {
            setCardModalOpen(false);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg mb-4">
              {editingCard ? 'Editar cartão' : 'Novo cartão de crédito'}
            </Text>

            {cardModalError ? (
              <Text className="font-poppins text-brand-black text-xs mb-3">
                {cardModalError}
              </Text>
            ) : null}

            <View className="gap-3">
              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Nome do cartão
                </Text>
                <TextInput
                  value={cardName}
                  onChangeText={setCardName}
                  onSubmitEditing={() => void handleSaveCard()}
                  returnKeyType="done"
                  placeholder="Ex.: Nubank, Inter..."
                  placeholderTextColor="#9CA3AF"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                />
                {cardFormErrors.name ? (
                  <Text className="font-poppins text-red-600 text-xs mt-1">
                    {cardFormErrors.name}
                  </Text>
                ) : null}
              </View>

              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1.5">
                  Banco / Instituição
                </Text>
                {isDesktop ? (
                  <View className="flex-row flex-wrap gap-2">
                    {CREDIT_CARD_BANKS.map((bank) => {
                      const selected = bank.code === cardBankCode;
                      return (
                        <Pressable
                          key={bank.code}
                          onPress={() => setCardBankCode(bank.code)}
                          className={
                            selected
                              ? 'flex-row items-center gap-1.5 rounded-full pl-1.5 pr-3 py-1.5 bg-brand-black border border-brand-black'
                              : 'flex-row items-center gap-1.5 rounded-full pl-1.5 pr-3 py-1.5 bg-brand-surface border border-brand-border'
                          }
                        >
                          <BankBadge
                            bankCode={bank.code}
                            size="sm"
                            inverted={selected}
                          />
                          <Text
                            className={
                              selected
                                ? 'font-poppins-medium text-white text-xs'
                                : 'font-poppins text-brand-black text-xs'
                            }
                          >
                            {bank.label}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                ) : (
                  <ScrollView
                    horizontal
                    showsHorizontalScrollIndicator={false}
                    contentContainerStyle={{ gap: 8 }}
                  >
                    {CREDIT_CARD_BANKS.map((bank) => {
                      const selected = bank.code === cardBankCode;
                      return (
                        <Pressable
                          key={bank.code}
                          onPress={() => setCardBankCode(bank.code)}
                          className={
                            selected
                              ? 'flex-row items-center gap-1.5 rounded-full pl-1.5 pr-3 py-1.5 bg-brand-black border border-brand-black'
                              : 'flex-row items-center gap-1.5 rounded-full pl-1.5 pr-3 py-1.5 bg-brand-surface border border-brand-border'
                          }
                        >
                          <BankBadge
                            bankCode={bank.code}
                            size="sm"
                            inverted={selected}
                          />
                          <Text
                            className={
                              selected
                                ? 'font-poppins-medium text-white text-xs'
                                : 'font-poppins text-brand-black text-xs'
                            }
                          >
                            {bank.label}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </ScrollView>
                )}
              </View>

              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Limite
                </Text>
                <TextInput
                  value={formatCurrency(cardLimitCents)}
                  onChangeText={(txt) => setCardLimitCents(extractDigitsToCents(txt))}
                  onSubmitEditing={() => void handleSaveCard()}
                  returnKeyType="done"
                  keyboardType="number-pad"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm"
                />
                {cardFormErrors.limitCents ? (
                  <Text className="font-poppins text-red-600 text-xs mt-1">
                    {cardFormErrors.limitCents}
                  </Text>
                ) : null}
              </View>

              <View className="flex-row gap-3">
                <View className="flex-1">
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Dia de fechamento
                  </Text>
                  <TextInput
                    value={closingDayText}
                    onChangeText={setClosingDayText}
                    onSubmitEditing={() => void handleSaveCard()}
                    returnKeyType="done"
                    keyboardType="number-pad"
                    maxLength={2}
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                  />
                  {cardFormErrors.closingDay ? (
                    <Text className="font-poppins text-red-600 text-xs mt-1">
                      {cardFormErrors.closingDay}
                    </Text>
                  ) : null}
                </View>

                <View className="flex-1">
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Dia de vencimento
                  </Text>
                  <TextInput
                    value={dueDayText}
                    onChangeText={setDueDayText}
                    onSubmitEditing={() => void handleSaveCard()}
                    returnKeyType="done"
                    keyboardType="number-pad"
                    maxLength={2}
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                  />
                  {cardFormErrors.dueDay ? (
                    <Text className="font-poppins text-red-600 text-xs mt-1">
                      {cardFormErrors.dueDay}
                    </Text>
                  ) : null}
                </View>
              </View>
            </View>

            <View className="flex-row gap-3 mt-6">
              <Pressable
                onPress={() => setCardModalOpen(false)}
                disabled={isSavingCard}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
              >
                <Text className="font-poppins-medium text-brand-black text-sm">
                  Cancelar
                </Text>
              </Pressable>

              <Pressable
                onPress={() => void handleSaveCard()}
                disabled={isSavingCard}
                className="flex-1 bg-brand-black rounded-full py-3 items-center"
              >
                {isSavingCard ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Salvar
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>

      {/* Modal Detalhe / Editar / Excluir Compra da Fatura */}
      <Modal
        visible={selectedItem !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (deletingAction === null) {
            setSelectedItem(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          {selectedItem ? (
            <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
              <Text className="font-poppins-semibold text-brand-black text-lg">
                {selectedItem.description}
              </Text>
              <Text className="font-poppins text-brand-muted text-xs mt-1">
                {formatShortPtBrDate(selectedItem.purchaseDate)} ·{' '}
                {selectedItem.categoryName} · Parcela{' '}
                {selectedItem.installmentNumber}/{selectedItem.installmentCount}
              </Text>
              <Text className="font-poppins-bold text-brand-black text-2xl mt-3 mb-5">
                {formatCurrency(-selectedItem.amountCents)}
              </Text>

              {itemError ? (
                <Text className="font-poppins text-red-600 text-xs mb-4">
                  {itemError}
                </Text>
              ) : null}

              <Pressable
                onPress={handleEditPurchase}
                disabled={deletingAction !== null}
                className="bg-brand-black rounded-full py-3.5 items-center mb-3 active:opacity-80"
              >
                <Text className="font-poppins-semibold text-white text-sm">
                  Editar compra
                </Text>
              </Pressable>

              {selectedItem.installmentCount > 1 ? (
                <Pressable
                  onPress={() => setPendingDeleteMode('installment')}
                  disabled={deletingAction !== null}
                  className="bg-brand-surface border border-brand-border rounded-full py-3.5 items-center mb-3 active:opacity-80"
                >
                  {deletingAction === 'installment' ? (
                    <ActivityIndicator color="#0A0A0A" />
                  ) : (
                    <Text className="font-poppins-semibold text-brand-black text-sm">
                      Excluir somente esta parcela ({selectedItem.installmentNumber}/
                      {selectedItem.installmentCount})
                    </Text>
                  )}
                </Pressable>
              ) : null}

              <Pressable
                onPress={() => setPendingDeleteMode('purchase')}
                disabled={deletingAction !== null}
                className="bg-brand-surface border border-brand-border rounded-full py-3.5 items-center mb-3 active:opacity-80"
              >
                {deletingAction === 'purchase' ? (
                  <ActivityIndicator color="#0A0A0A" />
                ) : (
                  <Text className="font-poppins-semibold text-brand-black text-sm">
                    {selectedItem.installmentCount > 1
                      ? 'Excluir compra (todas as parcelas)'
                      : 'Excluir compra'}
                  </Text>
                )}
              </Pressable>

              <Pressable
                onPress={() => setSelectedItem(null)}
                disabled={deletingAction !== null}
                className="py-2.5 items-center"
              >
                <Text className="font-poppins text-brand-muted text-sm">
                  Fechar
                </Text>
              </Pressable>
            </View>
          ) : null}
        </View>
      </Modal>

      {/* Modal Editar Fatura (datas e valor com estorno/ajuste em Outros) */}
      <Modal
        visible={editInvoiceModalOpen}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingInvoice) {
            setEditInvoiceModalOpen(false);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg mb-1">
              Editar fatura
            </Text>
            <Text className="font-poppins text-brand-muted text-xs mb-4">
              {formatMonthYearPtBr(year, month)}
            </Text>

            {editInvoiceError ? (
              <Text className="font-poppins text-brand-black text-xs mb-3">
                {editInvoiceError}
              </Text>
            ) : null}

            <View className="gap-3">
              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Valor total da fatura
                </Text>
                <TextInput
                  value={formatCurrency(editInvoiceTotalCents)}
                  onChangeText={(txt) =>
                    setEditInvoiceTotalCents(extractDigitsToCents(txt))
                  }
                  keyboardType="number-pad"
                  editable={!isSavingInvoice}
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-base"
                />
                {invoice && editInvoiceTotalCents < invoice.totalAmountCents ? (
                  <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                    Diferença de{' '}
                    {formatCurrency(
                      invoice.totalAmountCents - editInvoiceTotalCents
                    )}{' '}
                    será lançada como estorno na categoria Outros.
                  </Text>
                ) : invoice && editInvoiceTotalCents > invoice.totalAmountCents ? (
                  <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                    Diferença de{' '}
                    {formatCurrency(
                      editInvoiceTotalCents - invoice.totalAmountCents
                    )}{' '}
                    será lançada como ajuste na categoria Outros.
                  </Text>
                ) : null}
              </View>

              <View className="flex-row gap-3">
                <View className="flex-1">
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Fechamento
                  </Text>
                  <DateField
                    value={editInvoiceClosingDate}
                    onChange={setEditInvoiceClosingDate}
                    disabled={isSavingInvoice}
                  />
                </View>

                <View className="flex-1">
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Vencimento
                  </Text>
                  <DateField
                    value={editInvoiceDueDate}
                    onChange={setEditInvoiceDueDate}
                    disabled={isSavingInvoice}
                  />
                </View>
              </View>
            </View>

            <View className="flex-row gap-3 mt-6">
              <Pressable
                onPress={() => setEditInvoiceModalOpen(false)}
                disabled={isSavingInvoice}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
              >
                <Text className="font-poppins-medium text-brand-black text-sm">
                  Cancelar
                </Text>
              </Pressable>

              <Pressable
                onPress={() => void handleSaveInvoice()}
                disabled={isSavingInvoice}
                className="flex-1 bg-brand-black rounded-full py-3 items-center"
              >
                {isSavingInvoice ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Salvar
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>

      {/* Modal Editar / Excluir Pagamento de Fatura */}
      <Modal
        visible={selectedPayment !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (paymentAction === null) {
            setSelectedPayment(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          {selectedPayment ? (
            <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
              <Text className="font-poppins-semibold text-brand-black text-lg mb-4">
                Editar pagamento
              </Text>

              {editPaymentError ? (
                <Text className="font-poppins text-brand-black text-xs mb-3">
                  {editPaymentError}
                </Text>
              ) : null}

              <View className="gap-3">
                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Valor pago
                  </Text>
                  <TextInput
                    value={formatCurrency(editPaymentAmountCents)}
                    onChangeText={(txt) =>
                      setEditPaymentAmountCents(extractDigitsToCents(txt))
                    }
                    keyboardType="number-pad"
                    editable={paymentAction === null}
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-base"
                  />
                </View>

                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Data do pagamento
                  </Text>
                  <DateField
                    value={editPaymentDate}
                    onChange={setEditPaymentDate}
                    disabled={paymentAction !== null}
                  />
                </View>

                {accounts.length > 0 ? (
                  <View>
                    <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                      Conta de origem
                    </Text>
                    <View className="flex-row flex-wrap gap-2">
                      {accounts.map((acc) => {
                        const selected = acc.id === editPaymentAccountId;
                        return (
                          <Pressable
                            key={acc.id}
                            onPress={() => setEditPaymentAccountId(acc.id)}
                            disabled={paymentAction !== null}
                            className={
                              selected
                                ? 'rounded-full px-3.5 py-2 bg-brand-black border border-brand-black'
                                : 'rounded-full px-3.5 py-2 bg-brand-surface border border-brand-border'
                            }
                          >
                            <Text
                              className={
                                selected
                                  ? 'font-poppins-medium text-white text-xs'
                                  : 'font-poppins text-brand-black text-xs'
                              }
                            >
                              {acc.name}
                            </Text>
                          </Pressable>
                        );
                      })}
                    </View>
                  </View>
                ) : null}
              </View>

              <Pressable
                onPress={() => void handleSavePayment()}
                disabled={paymentAction !== null}
                className="bg-brand-black rounded-full py-3.5 items-center mt-5 mb-2.5 active:opacity-80"
              >
                {paymentAction === 'save' ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Salvar alterações
                  </Text>
                )}
              </Pressable>

              <Pressable
                onPress={() => void handleDeletePayment()}
                disabled={paymentAction !== null}
                className="bg-brand-surface border border-brand-border rounded-full py-3.5 items-center mb-2 active:opacity-80"
              >
                {paymentAction === 'delete' ? (
                  <ActivityIndicator color="#0A0A0A" />
                ) : (
                  <Text className="font-poppins-semibold text-brand-black text-sm">
                    Excluir pagamento
                  </Text>
                )}
              </Pressable>

              <Pressable
                onPress={() => setSelectedPayment(null)}
                disabled={paymentAction !== null}
                className="py-2 items-center"
              >
                <Text className="font-poppins text-brand-muted text-sm">
                  Fechar
                </Text>
              </Pressable>
            </View>
          ) : null}
        </View>
      </Modal>
      <ConfirmDialog
        visible={pendingDeleteMode !== null && selectedItem !== null}
        title={
          pendingDeleteMode === 'installment'
            ? 'Excluir somente esta parcela?'
            : 'Excluir compra?'
        }
        message={
          selectedItem
            ? pendingDeleteMode === 'installment'
              ? `A parcela ${selectedItem.installmentNumber}/${selectedItem.installmentCount} de "${selectedItem.description}" será removida desta fatura.`
              : `Tem certeza que deseja excluir "${selectedItem.description}" da fatura? Esta ação não pode ser desfeita.`
            : ''
        }
        confirmLabel="Excluir"
        isLoading={deletingAction !== null}
        onConfirm={() => {
          const mode = pendingDeleteMode;
          setPendingDeleteMode(null);
          if (mode === 'installment') {
            void handleDeleteSingleInstallment();
          } else if (mode === 'purchase') {
            void handleDeletePurchase();
          }
        }}
        onCancel={() => setPendingDeleteMode(null)}
      />
    </SafeAreaView>
  );
}
