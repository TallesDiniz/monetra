import { createElement } from 'react';
import { Platform, Pressable, Text, View } from 'react-native';
import { formatCurrency } from '@financas/shared';

export interface DonutChartSlice {
  id: number;
  label: string;
  amountCents: number;
  percentage: number;
  color: string;
}

interface DonutChartProps {
  slices: DonutChartSlice[];
  totalCents: number;
  isExpense?: boolean;
  selectedId: number | null;
  onSelect: (id: number | null) => void;
}

/**
 * Monochrome interactive donut chart:
 * - Web: crisp native SVG donut with clickable arcs and center summary.
 * - Mobile native: segmented proportional bar + center summary (zero extra dependencies).
 */
export function DonutChart({
  slices,
  totalCents,
  isExpense = true,
  selectedId,
  onSelect,
}: DonutChartProps) {
  if (slices.length === 0 || totalCents <= 0) {
    return null;
  }

  const selectedSlice = slices.find((s) => s.id === selectedId) ?? null;
  const centerLabel = selectedSlice ? selectedSlice.label : 'Total';
  const centerValueCents = selectedSlice ? selectedSlice.amountCents : totalCents;
  const centerSubtext = selectedSlice
    ? `${selectedSlice.percentage}% do período`
    : `${slices.length} ${slices.length === 1 ? 'categoria' : 'categorias'}`;

  const formattedCenterValue =
    isExpense && centerValueCents > 0
      ? formatCurrency(-centerValueCents)
      : formatCurrency(centerValueCents);

  const size = 188;
  const center = size / 2;
  const radius = 68;
  const circumference = 2 * Math.PI * radius;

  let cumulativeFraction = 0;

  return (
    <View className="items-center mb-5">
      {Platform.OS === 'web' ? (
        <View
          style={{
            width: size,
            height: size,
            position: 'relative',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          {createElement(
            'svg',
            {
              width: size,
              height: size,
              viewBox: `0 0 ${size} ${size}`,
              style: { overflow: 'visible' },
            },
            createElement('circle', {
              cx: center,
              cy: center,
              r: radius,
              fill: 'none',
              stroke: '#EFEFEF',
              strokeWidth: 22,
            }),
            ...slices.map((slice) => {
              const fraction = slice.amountCents / totalCents;
              const dashLength = Math.max(2, fraction * circumference);
              const dashOffset = -cumulativeFraction * circumference;
              cumulativeFraction += fraction;
              const isActive = selectedId === slice.id;
              const dimmed = selectedId !== null && !isActive;

              return createElement('circle', {
                key: slice.id,
                cx: center,
                cy: center,
                r: radius,
                fill: 'none',
                stroke: slice.color,
                strokeWidth: isActive ? 27 : 22,
                strokeDasharray: `${dashLength} ${circumference}`,
                strokeDashoffset: dashOffset,
                transform: `rotate(-90 ${center} ${center})`,
                opacity: dimmed ? 0.35 : 1,
                style: {
                  cursor: 'pointer',
                  transition: 'stroke-width 200ms ease, opacity 200ms ease',
                },
                onClick: () => onSelect(isActive ? null : slice.id),
              });
            })
          )}

          <View
            pointerEvents="none"
            style={{
              position: 'absolute',
              width: 112,
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Text
              numberOfLines={1}
              className="font-poppins text-brand-muted text-[11px] text-center"
            >
              {centerLabel}
            </Text>
            <Text
              numberOfLines={1}
              adjustsFontSizeToFit
              className="font-poppins-bold text-brand-black text-sm text-center mt-0.5"
            >
              {formattedCenterValue}
            </Text>
            <Text
              numberOfLines={1}
              className="font-poppins text-brand-muted text-[10px] text-center mt-0.5"
            >
              {centerSubtext}
            </Text>
          </View>
        </View>
      ) : (
        <View className="w-full items-center">
          <View className="bg-brand-surface border border-brand-border rounded-2xl px-5 py-3.5 items-center mb-3 w-full">
            <Text className="font-poppins text-brand-muted text-xs">
              {centerLabel}
            </Text>
            <Text className="font-poppins-bold text-brand-black text-lg mt-0.5">
              {formattedCenterValue}
            </Text>
            <Text className="font-poppins text-brand-muted text-[11px] mt-0.5">
              {centerSubtext}
            </Text>
          </View>
          <View className="h-4 w-full rounded-full overflow-hidden flex-row bg-brand-surface">
            {slices.map((slice) => {
              const isActive = selectedId === slice.id;
              const dimmed = selectedId !== null && !isActive;
              return (
                <Pressable
                  key={slice.id}
                  onPress={() => onSelect(isActive ? null : slice.id)}
                  style={{
                    flex: Math.max(1, slice.amountCents),
                    backgroundColor: slice.color,
                    opacity: dimmed ? 0.35 : 1,
                  }}
                />
              );
            })}
          </View>
        </View>
      )}

      {/* Interactive legend chips */}
      <View className="flex-row flex-wrap justify-center gap-2 mt-4">
        {slices.map((slice) => {
          const isActive = selectedId === slice.id;
          return (
            <Pressable
              key={slice.id}
              onPress={() => onSelect(isActive ? null : slice.id)}
              className={
                isActive
                  ? 'flex-row items-center rounded-full px-3 py-1 bg-brand-black border border-brand-black'
                  : 'flex-row items-center rounded-full px-3 py-1 bg-brand-surface border border-brand-border'
              }
            >
              <View
                style={{
                  width: 8,
                  height: 8,
                  borderRadius: 4,
                  backgroundColor: isActive ? '#FFFFFF' : slice.color,
                  marginRight: 6,
                }}
              />
              <Text
                className={
                  isActive
                    ? 'font-poppins-medium text-white text-[11px]'
                    : 'font-poppins text-brand-black text-[11px]'
                }
              >
                {slice.label} ({slice.percentage}%)
              </Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}
