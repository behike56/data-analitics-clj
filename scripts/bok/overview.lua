local source = 'data_science_bok/overview-map.json'

local function require_value(condition, message)
    assert(condition, source .. ': ' .. message)
end

local function escape(text)
    return (text:gsub('[&<>"\']', {
        ['&'] = '&amp;', ['<'] = '&lt;', ['>'] = '&gt;', ['"'] = '&quot;', ["'"] = '&#39;',
    }))
end

local function render_node(node)
    return ([=[
<a class="map-node" data-node="%s" href="%s">
  <strong>%s</strong>
  <span>%s</span>
</a>]=]):format(node.id, escape(node.href), escape(node.title), escape(node.summary))
end

return function(read_file, resolve_chapter)
    local ok, map = pcall(pandoc.json.decode, read_file(source))
    if not ok then
        error(source .. ': JSON の読み込みに失敗しました。' .. tostring(map))
    end
    require_value(type(map) == 'table' and type(map.nodes) == 'table' and #map.nodes > 1
        and type(map.relationships) == 'table' and type(map.shared) == 'table',
        'nodes、relationships、shared を定義してください。')

    local nodes = {}
    local function add_node(node, position)
        require_value(type(node) == 'table' and type(node.id) == 'string' and node.id:match('^[a-z][a-z0-9%-]*$'),
            position .. ' に有効なノード ID が必要です。')
        require_value(not nodes[node.id], 'ノード ID が重複しています: ' .. node.id)
        require_value(type(node.chapter) == 'string' and node.chapter ~= '', node.id .. ' に章参照が必要です。')
        require_value(type(node.summary) == 'string' and node.summary:match('%S'), node.id .. ' に説明が必要です。')
        node.href, node.title = resolve_chapter(node.chapter, source .. ' / ' .. node.id)
        nodes[node.id] = node
    end

    for i, node in ipairs(map.nodes) do
        add_node(node, 'nodes[' .. i .. ']')
    end
    require_value(type(map.shared.targets) == 'table' and #map.shared.targets > 0, 'shared.targets に対象が必要です。')
    local shared_targets = {}
    for _, id in ipairs(map.shared.targets) do
        require_value(nodes[id], '共通する観点のノードが見つかりません: ' .. tostring(id))
        require_value(not shared_targets[id], '共通する観点のノードが重複しています: ' .. id)
        shared_targets[id] = true
    end
    add_node(map.shared, 'shared')

    require_value(#map.relationships == #map.nodes - 1, '主列の隣り合うノードごとに関係が必要です。')
    local relationship_after = {}
    local next_node = {}
    for i = 1, #map.nodes - 1 do
        next_node[map.nodes[i].id] = map.nodes[i + 1].id
    end
    for i, edge in ipairs(map.relationships) do
        local position = 'relationships[' .. i .. ']'
        require_value(type(edge) == 'table' and nodes[edge.from] and nodes[edge.to],
            position .. ' の始点または終点のノードが見つかりません。')
        require_value(next_node[edge.from] == edge.to and not relationship_after[edge.from],
            position .. ' に未定義の隣接関係が必要です: ' .. edge.from .. ' → ' .. edge.to)
        require_value(type(edge.label) == 'string' and edge.label:match('%S'), position .. ' にラベルが必要です。')
        relationship_after[edge.from] = edge
    end

    local rail = {}
    local relationship_list = {}
    for _, node in ipairs(map.nodes) do
        rail[#rail + 1] = render_node(node)
        local edge = relationship_after[node.id]
        if edge then
            rail[#rail + 1] = ([=[
<div class="map-edge" data-from="%s" data-to="%s" aria-hidden="true">
  <svg width="12" height="32" viewBox="0 0 12 32"><path d="M6 0v30m-4-4 4 4 4-4"/></svg>
  <span>%s</span>
</div>]=]):format(edge.from, edge.to, escape(edge.label))
            relationship_list[#relationship_list + 1] = ('<li>%s → %s（%s）</li>')
                :format(escape(node.title), escape(nodes[edge.to].title), escape(edge.label))
        end
    end
    local shared_titles = {}
    for _, id in ipairs(map.shared.targets) do
        shared_titles[#shared_titles + 1] = escape(nodes[id].title)
    end
    relationship_list[#relationship_list + 1] = ('<li>%sは%sに共通します。</li>')
        :format(escape(map.shared.title), table.concat(shared_titles, '、'))

    return ([=[
<section class="overview-map" aria-labelledby="knowledge-map-title">
  <h2 id="knowledge-map-title">知識体系マップ</h2>
  <p id="knowledge-map-description">矢印は学習上のつながりを表します。</p>
  <div class="map-controls" hidden>
    <button type="button" data-action="clear" disabled>全体を表示</button>
    <div class="map-zoom" role="group" aria-label="表示倍率">
      <button type="button" data-action="zoom-out" aria-label="縮小">−</button>
      <output aria-label="現在の表示倍率">100%%</output>
      <button type="button" data-action="zoom-in" aria-label="拡大">＋</button>
      <button type="button" data-action="reset">全体に戻す</button>
    </div>
  </div>
  <div class="map-detail" id="map-selection-detail" hidden>
    <div role="status"><strong></strong><p></p></div>
    <a href="#knowledge-map-title">章を読む →</a>
  </div>
  <div class="map-viewport" tabindex="0" role="region" aria-label="知識体系の図" aria-describedby="knowledge-map-description">
    <div class="map-stage">
      <svg class="map-shared-lines" aria-hidden="true" focusable="false"></svg>
      <div class="map-rail">%s</div>
      <aside class="map-shared" data-shared-targets="%s" aria-label="共通する観点">
        <p>共通する観点</p>
        %s
      </aside>
    </div>
  </div>
  <details class="map-relationships">
    <summary>関係をテキストで読む</summary>
    <ul>%s</ul>
  </details>
</section>]=]):format(table.concat(rail, '\n'), table.concat(map.shared.targets, ' '), render_node(map.shared),
        table.concat(relationship_list, '\n'))
end
