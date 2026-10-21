import type { Insight } from "../../services/analyticsService";

interface InsightsFeedProps {
    insights: Insight[];
    onOpen: (insight: Insight) => void;
}

const TYPE_LABELS: Record<Insight["type"], string> = {
    "category-change": "Spending change",
    "price-increase": "Price change",
    "new-store": "New store",
    "uncategorized": "Tip",
    "largest-receipt": "Highlight",
};

const TONES: Record<Insight["tone"], { symbol: string; className: string }> = {
    negative: { symbol: "▲", className: "bg-red-50 text-red-700" },
    positive: { symbol: "▼", className: "bg-emerald-50 text-emerald-700" },
    neutral: { symbol: "●", className: "bg-indigo-50 text-indigo-700" },
};

export default function InsightsFeed({
    insights,
    onOpen,
}: InsightsFeedProps) {

    if (insights.length === 0) {
        return null;
    }

    return (
        <section
            aria-label="Insights"
            className="mb-6 max-w-5xl"
        >
            <ul className="-mx-1 flex snap-x gap-3 overflow-x-auto px-1 pb-2">
                {insights.map((insight) => {
                    const tone = TONES[insight.tone];

                    return (
                        <li
                            key={`${insight.type}-${insight.title}`}
                            className="w-64 shrink-0 snap-start sm:w-72"
                        >
                            <button
                                type="button"
                                onClick={() => onOpen(insight)}
                                className="flex h-full w-full flex-col rounded-2xl border border-gray-200 p-4 text-left transition-colors hover:border-indigo-300 hover:bg-indigo-50/40 focus-visible:outline-2 focus-visible:outline-indigo-500"
                            >
                                <span className="flex items-center gap-2 text-xs font-medium text-gray-500">
                                    <span
                                        aria-hidden
                                        className={`flex size-5 items-center justify-center rounded-full text-[10px] ${tone.className}`}
                                    >
                                        {tone.symbol}
                                    </span>
                                    {TYPE_LABELS[insight.type]}
                                </span>

                                <span className="mt-2 font-semibold text-gray-900">
                                    {insight.title}
                                </span>

                                <span className="mt-1 text-sm text-gray-600">
                                    {insight.detail}
                                </span>

                                <span className="mt-auto pt-3 text-xs font-medium text-indigo-700">
                                    {insight.link.item ? "See price history →" : "Show me →"}
                                </span>
                            </button>
                        </li>
                    );
                })}
            </ul>
        </section>
    );
}
