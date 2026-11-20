local output_dir = arg[1]
local reader = 'gfm+tex_math_dollars-raw_html'
PANDOC_VERSION:must_be_at_least('3.11', 'Pandoc 3.11 以降を用意してください。')

local function read_file(path)
    local file = assert(io.open(path, 'rb'))
    local content = assert(file:read('*a'))
    assert(file:close())
    return content
end

local function decode_url(text)
    return (text:gsub('%%(%x%x)', function(hex)
        return string.char(tonumber(hex, 16))
    end))
end

local function encode_url(text)
    return (text:gsub('[^A-Za-z0-9._~-]', function(byte)
        return string.format('%%%02X', byte:byte())
    end))
end

local function read_page(source)
    local filename = pandoc.path.filename(source)
    local is_index = filename == 'README.md'
    local output = is_index and 'index.html' or filename:gsub('%.md$', '.html')
    local document = pandoc.read(read_file(source), reader)
    local headings = {}
    local title
    document:walk({
        Header = function(heading)
            headings[heading.identifier] = true
            if heading.level == 1 and not title then
                title = pandoc.utils.stringify(heading.content)
            end
        end,
    })
    assert(title and title ~= '', source .. ': H1 の見出しが必要です。')
    return {
        source = source,
        output = output,
        is_index = is_index,
        document = document,
        headings = headings,
        title = title,
    }
end

local pages_by_source = {}
local pages = {}
local outputs = {}
for i = 2, #arg do
    local page = read_page(arg[i])
    local output_key = page.output:lower()
    assert(not outputs[output_key], page.source .. ': 出力ファイル名が重複しています。')
    outputs[output_key] = true
    pages_by_source[page.source] = page
    table.insert(pages, page)
end
assert(pages_by_source['data_science_bok/README.md'], 'data_science_bok/README.md が見つかりません。')

local function resolve_local_link(target, page, context)
    local path, fragment = target:match('^([^#]*)#?(.*)$')
    path = decode_url(path)
    assert(not path:match('^/') and not path:find('\\', 1, true),
        context .. ': 章への相対リンクが必要です: ' .. target)
    local destination = page
    if path ~= '' then
        local source_dir = pandoc.path.directory(page.source)
        local source_path = pandoc.path.normalize(pandoc.path.join({source_dir, path}))
        destination = pages_by_source[source_path]
        assert(destination, context .. ': リンク先の章が見つかりません: ' .. target)
    end
    local href = path == '' and '' or encode_url(destination.output)
    if fragment ~= '' then
        local heading = decode_url(fragment)
        assert(destination.headings[heading], context .. ': リンク先の見出しが見つかりません: ' .. target)
        href = href .. '#' .. encode_url(heading)
    end
    return href, destination.title
end

local function rewrite_link(link, page)
    local target = link.target
    local scheme = decode_url(target):match('^%s*([%a][%w+.-]*):')
    if scheme then
        scheme = scheme:lower()
        assert(scheme == 'https' or scheme == 'http', page.source .. ': 許可されていない URL: ' .. target)
        assert(target:lower():match('^https?://[^/?#%s]'), page.source .. ': 有効な外部 URL が必要です: ' .. target)
        return link
    end
    link.target = resolve_local_link(target, page, page.source)
    return link
end

local overview_page = assert(pages_by_source['data_science_bok/01-overview.md'],
    'data_science_bok/01-overview.md が見つかりません。')
local render_overview = dofile('scripts/bok/overview.lua')
local overview = render_overview(read_file, function(chapter, context)
    local path = chapter:match('^[^#]+')
    assert(path and path:match('%.md$'), context .. ': Markdown の章参照が必要です。')
    return resolve_local_link(chapter, overview_page, context)
end)

local template_path = 'scripts/bok/page.html'
local template = pandoc.template.compile(read_file(template_path), template_path)
for _, page in ipairs(pages) do
    local document = page.document:walk({
        Link = function(link)
            return rewrite_link(link, page)
        end,
        Table = function(tbl)
            return pandoc.Div({tbl}, {class = 'table-scroll'})
        end,
        -- The GFM reader can still produce raw HTML nodes with raw_html disabled.
        RawBlock = function() return {} end,
        RawInline = function() return {} end,
        Image = function()
            error(page.source .. ': このビューアーは画像の埋め込みに対応していません。')
        end,
    })
    document.meta = {
        title = pandoc.Inlines({pandoc.Str(page.title)}),
        chapter = not page.is_index,
        overview = page == overview_page,
    }
    if page == overview_page then
        local position = 1
        for i, block in ipairs(document.blocks) do
            if block.tag == 'Header' and block.level == 1 then
                position = i + 1
                break
            end
        end
        -- Only the validated, escaped map is inserted after the raw HTML filter.
        document.blocks:insert(position, pandoc.RawBlock('html', overview))
    end
    local html = pandoc.write(document, 'html5', {html_math_method = 'mathml', template = template})
    local file = assert(io.open(pandoc.path.join({output_dir, page.output}), 'wb'))
    assert(file:write(html, '\n'))
    assert(file:close())
end
