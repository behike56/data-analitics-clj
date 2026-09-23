# Graph Report - data-analitics-clj  (2026-09-23)

## Corpus Check
- 25 files · ~102,622 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 150 nodes · 274 edges · 14 communities (12 shown, 2 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 4 edges (avg confidence: 0.82)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- データ分析知識体系
- 品質ゲートテスト
- 分析モデルと評価
- Python品質ゲート
- Bash安全性検査
- Clojure可視化とCI
- 変更ファイル検出
- 品質ゲート実行制御
- Bash検査テスト
- 状態と指紋管理
- 実行ポリシー
- 品質状態評価
- データリーケージ防止
- Git・PR運用

## God Nodes (most connected - your core abstractions)
1. `assert_contains()` - 13 edges
2. `test-python-quality-gate.sh script` - 11 edges
3. `new_repo()` - 11 edges
4. `fake_tools()` - 10 edges
5. `test_deleted_python_file_runs_project_checks_without_deleted_formatter_target()` - 8 edges
6. `Data analysis body of knowledge` - 8 edges
7. `main()` - 7 edges
8. `main()` - 7 edges
9. `run_post_tool()` - 7 edges
10. `build_project_file_list_from_paths()` - 7 edges

## Surprising Connections (you probably didn't know these)
- `Clay and Vega-Lite visualization generation` --references--> `Data visualization index`  [EXTRACTED]
  README.md → docs/index.html
- `Local quality checks` --references--> `Static quality gate`  [EXTRACTED]
  README.md → .github/workflows/static_quality_gate.yaml
- `Correlation does not imply causation` --semantically_similar_to--> `Association versus causal question boundary`  [INFERRED] [semantically similar]
  docs/data_science_bok/02-foundations.md → docs/data_science_bok/03-analysis-objectives.md
- `Sales by category chart` --semantically_similar_to--> `Total quantity sold by product chart`  [INFERRED] [semantically similar]
  docs/.clay.html → docs/product_quantity_bar_chart.html/.clay.html
- `Total quantity sold by product chart` --semantically_similar_to--> `Average quantity sold by weekday chart`  [INFERRED] [semantically similar]
  docs/product_quantity_bar_chart.html/.clay.html → docs/weekday_avg_quantity_bar_chart.html/.clay.html

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Data analysis knowledge layers** — docs_data_science_bok_01_overview_data_properties, docs_data_science_bok_01_overview_probability_distributions, docs_data_science_bok_01_overview_analysis_objectives, docs_data_science_bok_01_overview_analysis_tasks_methods, docs_data_science_bok_01_overview_models_algorithms, docs_data_science_bok_01_overview_estimation_learning, docs_data_science_bok_01_overview_evaluation_judgment, docs_data_science_bok_01_overview_preprocessing_cross_cutting [EXTRACTED 1.00]
- **Model estimation and evaluation flow** — docs_data_science_bok_05_models_algorithms_linear_regression, docs_data_science_bok_06_estimation_learning_least_squares, docs_data_science_bok_06_estimation_learning_maximum_likelihood, docs_data_science_bok_06_estimation_learning_gradient_descent, docs_data_science_bok_07_evaluation_statistical_judgment_rmse [INFERRED 0.85]
- **Preprocessing transformation family** — docs_data_science_bok_08_preprocessing_feature_transformation_standardization, docs_data_science_bok_08_preprocessing_feature_transformation_min_max_normalization, docs_data_science_bok_08_preprocessing_feature_transformation_norm_normalization, docs_data_science_bok_08_preprocessing_feature_transformation_decorrelation, docs_data_science_bok_08_preprocessing_feature_transformation_whitening [EXTRACTED 1.00]

## Communities (14 total, 2 thin omitted)

### Community 0 - "データ分析知識体系"
Cohesion: 0.08
Nodes (29): Analysis objectives layer, Analysis tasks and methods layer, Data analysis knowledge hierarchy, Data properties, Estimation and learning layer, Evaluation and statistical judgment layer, Models and algorithms layer, Preprocessing as a cross-cutting concern (+21 more)

### Community 1 - "品質ゲートテスト"
Cohesion: 0.30
Nodes (22): assert_contains(), assert_empty(), assert_not_contains(), commit_repo(), fake_tools(), make_fake_tool(), new_repo(), not_ok() (+14 more)

### Community 2 - "分析モデルと評価"
Cohesion: 0.13
Nodes (18): Analysis tasks and methods, Statistical causal inference, Classification task, Statistical hypothesis testing, Regression task, Causal interpretation requires study design, Decision tree, Linear regression (+10 more)

### Community 3 - "Python品質ゲート"
Cohesion: 0.21
Nodes (13): build_tool_command(), emit_block_json(), json_escape(), log_skipped(), mark_check_ran(), project_relative(), quote_command(), run_command() (+5 more)

### Community 4 - "Bash安全性検査"
Cohesion: 0.33
Nodes (12): check_deny_patterns(), check_redirects(), contains_match(), debug(), emit_deny(), is_forbidden_output_path(), log_event(), main() (+4 more)

### Community 5 - "Clojure可視化とCI"
Cohesion: 0.21
Nodes (12): Clojure quality checks, Static quality gate, GitHub Actions workflow quality checks, Sales by category chart, Data visualization index, Total quantity sold by product chart, Quantity sold histogram, Sales amount histogram (+4 more)

### Community 6 - "変更ファイル検出"
Cohesion: 0.24
Nodes (11): build_all_dirty_project_file_list(), build_project_file_list_from_paths(), build_run_file_list(), build_still_dirty_file_list(), emit_python_path_from_hook_value(), extract_hook_python_paths(), find_project_root(), is_dirty_python_path() (+3 more)

### Community 7 - "品質ゲート実行制御"
Cohesion: 0.32
Nodes (8): build_active_project_file_list(), drain_stdin(), ensure_state_dir(), main(), run_status(), run_stop(), python-quality-gate.sh script, usage()

### Community 8 - "Bash検査テスト"
Cohesion: 0.53
Nodes (5): assert_decision(), CHECK_BASH_LOG, run_hook(), section(), test_check_bash.sh script

### Community 9 - "状態と指紋管理"
Cohesion: 0.50
Nodes (4): fingerprint_from_list(), run_post_tool(), sha256_file(), write_state()

### Community 10 - "実行ポリシー"
Cohesion: 0.67
Nodes (3): Execpolicy decision precedence, Codex execpolicy rules, Narrow allow policy

### Community 11 - "品質状態評価"
Cohesion: 1.00
Nodes (3): evaluate_state(), require_zero_check(), state_get()

## Knowledge Gaps
- **18 isolated node(s):** `CHECK_BASH_LOG`, `GitHub Actions workflow quality checks`, `Clojure quality checks`, `AI agent Git and PR policy`, `Data properties` (+13 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **2 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Data analysis body of knowledge` connect `データ分析知識体系` to `分析モデルと評価`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Why does `Analysis tasks and methods` connect `分析モデルと評価` to `データ分析知識体系`?**
  _High betweenness centrality (0.054) - this node is a cross-community bridge._
- **What connects `CHECK_BASH_LOG`, `GitHub Actions workflow quality checks`, `Clojure quality checks` to the rest of the system?**
  _18 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `データ分析知識体系` be split into smaller, more focused modules?**
  _Cohesion score 0.07881773399014778 - nodes in this community are weakly interconnected._
- **Should `分析モデルと評価` be split into smaller, more focused modules?**
  _Cohesion score 0.13071895424836602 - nodes in this community are weakly interconnected._