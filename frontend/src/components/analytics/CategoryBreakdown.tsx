import type { CategorySpent } from "../../services/analyticsService";
import { formatAmount } from "../../utils/format";

interface CategoryBreakdownProps {
    categories: CategorySpent[];
}

export default function CategoryBreakdown({
    categories,
}: CategoryBreakdownProps) {

    const categoryTotal =
        categories.reduce(
            (sum, category) => sum + category.totalSpent,
            0
        );

    return (
        <div className="rounded-2xl border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900">
                Spending by category
            </h2>

            {categories.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No category data yet.
                </p>
            ) : (
                <ul className="mt-4 space-y-4">
                    {categories.map((category) => {
                        const share =
                            categoryTotal > 0
                                ? (category.totalSpent / categoryTotal) * 100
                                : 0;

                        return (
                            <li key={category.category}>
                                <div className="flex items-baseline justify-between gap-4 text-sm">
                                    <span className="font-medium text-gray-700">
                                        {category.category}
                                    </span>

                                    <span className="text-gray-900">
                                        {formatAmount(category.totalSpent)} kr
                                    </span>
                                </div>

                                <div className="mt-1.5 h-2 rounded-full bg-gray-100">
                                    <div
                                        className="h-2 rounded-full bg-indigo-500"
                                        style={{
                                            width: `${share}%`,
                                        }}
                                    />
                                </div>

                                <p className="mt-1 text-xs text-gray-500">
                                    {share.toFixed(1)} % · {category.itemCount} {category.itemCount === 1 ? "item" : "items"}
                                </p>
                            </li>
                        );
                    })}
                </ul>
            )}
        </div>
    );
}
